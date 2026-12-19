import fs from 'node:fs';
import path from 'node:path';

const args = process.argv.slice(2);
const distDir = args.find((arg) => !arg.startsWith('--'));
const cdnBaseIndex = args.indexOf('--cdn-base');
const cdnBaseRaw = cdnBaseIndex >= 0 ? args[cdnBaseIndex + 1] : '';
const cdnBase = cdnBaseRaw ? (cdnBaseRaw.endsWith('/') ? cdnBaseRaw : `${cdnBaseRaw}/`) : '';

if (!distDir) {
  console.error('Usage: node scripts/prepare-web-deploy.mjs <distDir> [--cdn-base <url>]');
  process.exit(1);
}

const indexPath = path.join(distDir, 'index.html');
const jsPath = path.join(distDir, 'webApp.js');
for (const required of [indexPath, jsPath]) {
  if (!fs.existsSync(required)) {
    console.error(`Missing required build output: ${required}`);
    process.exit(1);
  }
}

const bundle = fs.readFileSync(jsPath, 'utf8');
const wasmFiles = [...new Set(
  [...bundle.matchAll(/\b[0-9a-f]{16,}\.wasm\b/g)]
    .map((match) => match[0])
    .filter((file) => fs.existsSync(path.join(distDir, file))),
)];

if (wasmFiles.length === 0) {
  console.warn('No hashed .wasm files found in webApp.js; skipping wasm preloads.');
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
html = html.replace('</head>', `${preloadBlock}\n</head>`);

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

console.log(
  `Prepared ${indexPath}: ${wasmFiles.length} wasm preload(s), ` +
    (cdnBase ? `assets served from ${cdnBase} with local fallback` : 'assets served locally'),
);
