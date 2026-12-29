import fs from 'node:fs';
import path from 'node:path';

const args = process.argv.slice(2);
const [distDir, ...options] = args;
if (!distDir || distDir.startsWith('--') ||
    (options.length !== 0 && (options.length !== 2 || options[0] !== '--cdn-base'))) {
  console.error('Usage: node scripts/prepare-web-deploy.mjs <distDir> [--cdn-base <url>]');
  process.exit(1);
}

let cdnBase = '';
if (options.length) {
  try {
    const url = new URL(options[1]);
    if (url.protocol !== 'https:' || url.username || url.password || url.search || url.hash ||
        /["'<>\s]/.test(options[1])) throw new Error('Invalid CDN URL');
    cdnBase = url.href.endsWith('/') ? url.href : `${url.href}/`;
  } catch {
    console.error('--cdn-base must be an HTTPS directory URL without credentials, query or fragment');
    process.exit(1);
  }
}

const indexPath = path.join(distDir, 'index.html');
const jsPath = path.join(distDir, 'webApp.js');
for (const required of [indexPath, jsPath, path.join(distDir, 'styles.css'), path.join(distDir, 'composeResources')]) {
  if (!fs.existsSync(required)) {
    console.error(`Missing required build output: ${required}`);
    process.exit(1);
  }
}

const bundle = fs.readFileSync(jsPath, 'utf8');
const wasmFiles = [...new Set(
  [...bundle.matchAll(/\b[0-9a-f]{16,}\.wasm\b/g)]
    .map((match) => match[0]),
)];

if (wasmFiles.length === 0) {
  console.error('No hashed .wasm files found in webApp.js; expected a Wasm production distribution');
  process.exit(1);
}
for (const file of wasmFiles) {
  const wasmPath = path.join(distDir, file);
  if (!fs.existsSync(wasmPath) || !fs.readFileSync(wasmPath).subarray(0, 4).equals(Buffer.from([0, 97, 115, 109]))) {
    console.error(`Missing or invalid Wasm build output: ${wasmPath}`);
    process.exit(1);
  }
}

const preloads = [
  `<link rel="preload" href="${cdnBase}webApp.js" as="script">`,
  ...wasmFiles.map(
    (file) => `<link rel="preload" href="${cdnBase}${file}" as="fetch" crossorigin="anonymous">`,
  ),
].join('\n    ');

let html = fs.readFileSync(indexPath, 'utf8');

const preloadBlock = `    <!-- web-preloads:start -->\n    ${preloads}\n    <!-- web-preloads:end -->`;
const existingPreloads = /\s*<!-- web-preloads:start -->[\s\S]*?<!-- web-preloads:end -->/;
html = html.replace(existingPreloads, '');
html = html.replace(/\s*<\/head>/, `\n${preloadBlock}\n</head>`);

const scriptTag = /<script\b[^>]*\bsrc=["'][^"']*webApp\.js["'][^>]*>\s*<\/script>/;
if (!scriptTag.test(html)) {
  console.error('Could not find the webApp.js script tag in index.html');
  process.exit(1);
}

if (cdnBase) {
  const fallback = "var s=document.createElement('script');s.src='webApp.js';document.body.appendChild(s);";
  html = html.replace(
    scriptTag,
    `<script src="${cdnBase}webApp.js" onerror="${fallback}"></script>`,
  );
} else {
  html = html.replace(scriptTag, '<script src="webApp.js"></script>');
}

fs.writeFileSync(indexPath, html);
fs.writeFileSync(path.join(distDir, '.nojekyll'), '');

console.log(
  `Prepared ${indexPath}: ${wasmFiles.length} wasm preload(s), ` +
    (cdnBase ? `assets served from ${cdnBase} with script-load fallback` : 'assets served locally'),
);
