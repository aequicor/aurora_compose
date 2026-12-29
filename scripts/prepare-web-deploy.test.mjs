import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';

const script = fileURLToPath(new URL('./prepare-web-deploy.mjs', import.meta.url));
const wasm = '0123456789abcdef0123.wasm';

function fixture(t) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'aurora-pages-'));
  t.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  fs.writeFileSync(path.join(dir, 'index.html'), '<html><head></head><body><script src="webApp.js"></script></body></html>');
  fs.writeFileSync(path.join(dir, 'webApp.js'), `const wasm = "${wasm}";`);
  fs.writeFileSync(path.join(dir, wasm), Buffer.from([0, 97, 115, 109, 1, 0, 0, 0]));
  fs.writeFileSync(path.join(dir, 'styles.css'), '');
  fs.mkdirSync(path.join(dir, 'composeResources'));
  return dir;
}

function run(...args) {
  return spawnSync(process.execPath, [script, ...args], { encoding: 'utf8' });
}

test('standalone output uses relative URLs, parallel Wasm preloads and no Jekyll', (t) => {
  const dir = fixture(t);
  const result = run(dir);
  assert.equal(result.status, 0, result.stderr);
  const html = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');
  assert.ok(html.includes(`href="${wasm}" as="fetch" crossorigin="anonymous"`));
  assert.ok(html.includes('href="webApp.js" as="script"'));
  assert.ok(!html.includes('href="/'));
  assert.ok(fs.existsSync(path.join(dir, '.nojekyll')));
  assert.equal(run(dir).status, 0);
  assert.equal(fs.readFileSync(path.join(dir, 'index.html'), 'utf8'), html);
});

test('CDN setup is idempotent and can be reverted to standalone', (t) => {
  const dir = fixture(t);
  assert.equal(run(dir).status, 0);
  const local = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');
  const cdn = 'https://cdn.jsdelivr.net/gh/owner/repo@abc/';
  assert.equal(run(dir, '--cdn-base', cdn.slice(0, -1)).status, 0);
  const html = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');
  assert.ok(html.includes(`src="${cdn}webApp.js" onerror=`));
  assert.ok(html.includes(`href="${cdn}${wasm}"`));
  assert.ok(html.includes("s.src='webApp.js'"));
  assert.equal(run(dir, '--cdn-base', cdn).status, 0);
  assert.equal(fs.readFileSync(path.join(dir, 'index.html'), 'utf8'), html);
  assert.equal(run(dir).status, 0);
  assert.equal(fs.readFileSync(path.join(dir, 'index.html'), 'utf8'), local);
});

for (const file of ['index.html', 'webApp.js', 'styles.css', 'composeResources', wasm]) {
  test(`incomplete distribution fails before rewriting HTML: ${file}`, (t) => {
    const dir = fixture(t);
    fs.rmSync(path.join(dir, file), { recursive: true });
    const result = run(dir);
    assert.notEqual(result.status, 0);
    assert.match(result.stderr, /Missing/);
    if (file !== 'index.html') {
      assert.ok(!fs.readFileSync(path.join(dir, 'index.html'), 'utf8').includes('web-preloads'));
    }
  });
}

test('invalid Wasm and a JS-only bundle are rejected', (t) => {
  const dir = fixture(t);
  fs.writeFileSync(path.join(dir, wasm), '<html>404</html>');
  assert.match(run(dir).stderr, /invalid Wasm/);
  fs.writeFileSync(path.join(dir, 'webApp.js'), 'console.log("JS only")');
  assert.match(run(dir).stderr, /expected a Wasm production distribution/);
});

test('a missing entry script fails without rewriting HTML', (t) => {
  const dir = fixture(t);
  fs.writeFileSync(path.join(dir, 'index.html'), '<html><head></head><body></body></html>');
  assert.match(run(dir).stderr, /Could not find/);
  assert.equal(fs.readFileSync(path.join(dir, 'index.html'), 'utf8'), '<html><head></head><body></body></html>');
});

test('invalid arguments and unsafe CDN URLs are rejected', (t) => {
  const dir = fixture(t);
  for (const args of [[], ['--cdn-base'], [dir, '--cdn-base'], [dir, '--unknown'],
    [dir, '--cdn-base', 'http://cdn.example/'], [dir, '--cdn-base', 'https://user:pass@cdn.example/'],
    [dir, '--cdn-base', 'https://cdn.example/?x=1'], [dir, '--cdn-base', 'https://cdn.example/#fragment'],
    [dir, '--cdn-base', 'https://cdn.example/" onload="bad']]) {
    assert.notEqual(run(...args).status, 0, JSON.stringify(args));
  }
});
