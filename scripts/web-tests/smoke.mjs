import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import http from 'node:http';
import path from 'node:path';
import { chromium } from 'playwright';

const dist = path.resolve(process.argv[2] ?? 'webApp/build/dist/wasmJs/productionExecutable');
const output = path.resolve(process.env.WEB_SMOKE_OUTPUT ?? 'build/reports/web-smoke');
const prefix = '/aurora_compose/';
const html = await fs.readFile(path.join(dist, 'index.html'), 'utf8');
const cdnScript = html.match(/<script\b[^>]*src="(https:\/\/[^" ]+\/webApp\.js)"/);
const cdnBase = cdnScript?.[1].replace(/webApp\.js$/, '');
const mime = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css',
  '.wasm': 'application/wasm', '.ttf': 'font/ttf', '.otf': 'font/otf', '.woff2': 'font/woff2' };
await fs.mkdir(output, { recursive: true });

async function asset(relative) {
  const file = path.resolve(dist, relative);
  assert.ok(file.startsWith(`${dist}${path.sep}`), `Path outside distribution: ${relative}`);
  return { body: await fs.readFile(file), contentType: mime[path.extname(file)] ?? 'application/octet-stream' };
}

// A real HTTP origin with no root-level assets catches broken project-site URLs.
const server = http.createServer(async (request, response) => {
  try {
    const url = new URL(request.url, 'http://localhost');
    if (url.pathname === '/favicon.ico') { response.writeHead(204).end(); return; }
    if (!url.pathname.startsWith(prefix)) { response.writeHead(404).end(); return; }
    const file = await asset(decodeURIComponent(url.pathname.slice(prefix.length)) || 'index.html');
    response.writeHead(200, { 'Content-Type': file.contentType });
    response.end(file.body);
  } catch {
    response.writeHead(404).end();
  }
});
await new Promise((resolve, reject) => {
  server.once('error', reject);
  server.listen(0, '127.0.0.1', resolve);
});
const origin = `http://127.0.0.1:${server.address().port}`;
const results = [];
let browser;

async function paint(page) {
  await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve))));
}

async function checkBrowserText(page, dark) {
  const brand = page.locator('.aurora-text').filter({ hasText: /^Aurora UI Kit$/ });
  await brand.waitFor({ state: 'visible' });
  const result = await brand.evaluate(async (node) => {
    await document.fonts.ready;
    const style = getComputedStyle(node);
    const fonts = [...document.fonts].filter((font) => font.status === 'loaded');
    return {
      inter: style.fontFamily.includes('AuroraInter') && fonts.some((font) => font.family === 'AuroraInter'),
      color: style.color,
      hiddenFromA11y: node.getAttribute('aria-hidden'),
      pointerEvents: getComputedStyle(node.parentElement).pointerEvents,
    };
  });
  // The canvas owns semantics and input. Only the visible glyphs belong to HTML.
  assert.deepEqual(result, {
    inter: true, color: dark ? 'rgb(255, 255, 255)' : 'rgb(16, 17, 20)',
    hiddenFromA11y: 'true', pointerEvents: 'none',
  });
}

async function checkDropdownText(page) {
  // Popup rectangles may change. The text container and its mask must stay mounted.
  const brand = page.locator('.aurora-text').filter({ hasText: /^Aurora UI Kit$/ });
  const node = await brand.elementHandle();
  const mask = await page.locator('#aurora-popup-mask').elementHandle();
  const layer = await node.evaluateHandle(el => el.parentElement.parentElement);
  const geometry = () => layer.evaluate(el => ({
    connected: el.isConnected, width: el.clientWidth, height: el.clientHeight,
    mask: getComputedStyle(el).maskImage,
  }));
  const initial = await geometry();
  assert.match(initial.mask, /#aurora-popup-mask/);
  assert.equal(await mask.evaluate(el => el.querySelectorAll('rect[rx]').length), 0);
  const before = await brand.screenshot();
  await page.mouse.click(1204, 156); // State selector in the property editor.
  await page.waitForFunction(() => {
    const panel = document.querySelector('#aurora-popup-mask rect[rx]');
    return panel && Number(panel.getAttribute('width')) > 0 && Number(panel.getAttribute('opacity')) === 1;
  });
  const menu = page.locator('.aurora-menu-layer');
  const item = menu.locator('.aurora-menu-label').filter({ hasText: /^Все$/ });
  await item.waitFor({ state: 'visible' });
  assert.equal(await menu.getAttribute('aria-hidden'), 'true');
  assert.equal(await item.evaluate(el => getComputedStyle(el).pointerEvents), 'none');
  assert.match(await item.evaluate(el => getComputedStyle(el).fontFamily), /AuroraInter/);
  assert.ok(await item.evaluate(el => el.firstElementChild.getBoundingClientRect().width > 0));
  assert.deepEqual(await geometry(), initial);
  assert.ok(await mask.evaluate(el => el.isConnected), 'Opening the selector replaced the mask');
  assert.ok(await node.evaluate(el => el.isConnected), 'Opening the selector replaced the HTML brand');
  assert.ok(before.equals(await brand.screenshot()), 'Opening the selector changed the rendered text');
  await page.keyboard.press('Escape');
  await page.locator('#aurora-popup-mask rect[rx]').waitFor({ state: 'detached' });
  await menu.waitFor({ state: 'detached' });
  assert.ok(await mask.evaluate(el => el.isConnected), 'Closing the selector removed the mask');
  assert.deepEqual(await geometry(), initial);
  assert.ok(before.equals(await brand.screenshot()), 'Closing the selector changed the rendered text');
}

async function checkBrowserInput(page) {
  // The gallery search stays mounted as results change. Exercise real editing
  // and verify that the visible HTML follows the Compose selection.
  const search = page.locator('.aurora-editor').filter({ hasText: /^Aurora 42$/ });
  await page.mouse.click(105, 93);
  await page.locator('.compose-backing-field:focus').waitFor({ state: 'attached' });
  await paint(page);
  await page.keyboard.insertText('Aurora 42');
  await search.waitFor({ state: 'visible' });
  assert.equal(await search.getAttribute('aria-hidden'), 'true');
  assert.equal(await search.evaluate(node => getComputedStyle(node).pointerEvents), 'none');
  const field = await search.boundingBox();
  const centerY = field.y + field.height / 2;
  const canvas = page.locator('canvas').first();
  const cursor = () => canvas.evaluate(node => getComputedStyle(node).cursor);
  assert.equal(await cursor(), 'text');
  await page.mouse.move(field.x + field.width + 16, centerY); // Center of the 32 px clear slot.
  await paint(page);
  assert.equal(await cursor(), 'pointer');
  await page.locator('.compose-backing-field:focus').waitFor({ state: 'attached' });
  await page.mouse.move(105, centerY);
  await paint(page);
  assert.equal(await cursor(), 'text');
  await page.keyboard.press('Shift+ArrowLeft');
  await paint(page);
  await page.keyboard.insertText('Я');
  await page.locator('.aurora-editor').filter({ hasText: /^Aurora 4Я$/ }).waitFor({ state: 'visible' });
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.press('Backspace');
  await page.waitForFunction(() => [...document.querySelectorAll('.aurora-editor')].some(node => {
    const rect = node.getBoundingClientRect();
    return rect.left < 240 && rect.top < 110 && !node.textContent;
  }));

  // Navigate through the search results. HTML glyphs must not intercept the click.
  await page.keyboard.insertText('Текстовая область Material');
  const title = page.locator('.aurora-text:not(.aurora-editor)').filter({ hasText: /^Текстовая\s*область\s*Material$/ });
  await title.waitFor({ state: 'visible' });
  const bounds = await title.boundingBox();
  await page.mouse.click(bounds.x + 5, bounds.y + 8);
  await page.locator('.aurora-text').filter({ hasText: /\| MaterialTextArea$/ }).waitFor({ state: 'visible' });
  const editor = await page.waitForFunction(() => {
    const field = [...document.querySelectorAll('.aurora-editor')].find(node => {
      const r = node.getBoundingClientRect();
      return r.left > 272 && r.left < 840 && r.top < 200 && getComputedStyle(node).visibility === 'visible';
    });
    if (field) {
      const r = field.getBoundingClientRect();
      return { x: r.left + 8, y: r.top + 8 };
    }
  });
  const { x, y } = await editor.jsonValue();
  await page.mouse.click(x, y);
  const backing = page.locator('div.compose-backing-field:focus');
  await backing.waitFor({ state: 'attached' });
  await paint(page);
  await page.keyboard.insertText('Строка');
  await page.locator('.aurora-editor').filter({ hasText: /^Строка$/ }).first().waitFor({ state: 'visible' });
  await page.keyboard.press('Enter');
  await backing.filter({ hasText: /^Строка\n$/ }).waitFor({ state: 'attached' });
  await paint(page);
  await page.keyboard.insertText('Line 2');
  await page.waitForFunction(() => [...document.querySelectorAll('.aurora-editor')].some(node =>
    node.children.length === 2 && node.firstElementChild.textContent === 'Строка' &&
    node.lastElementChild.textContent === 'Line 2'));
  await page.reload({ waitUntil: 'networkidle' });
  await page.locator('canvas').waitFor({ state: 'visible' });
  await checkBrowserText(page, false);
}

async function snapshot(page, name) {
  await paint(page);
  await page.mouse.move(0, 0);
  // Compose animations run in Wasm rather than CSS. Wait for the rendered pixels to settle.
  let png;
  let stableFrames = 0;
  for (let attempt = 0; attempt < 30 && stableFrames < 2; attempt++) {
    await page.waitForTimeout(100);
    const frame = await page.screenshot();
    stableFrames = png?.equals(frame) ? stableFrames + 1 : 0;
    png = frame;
  }
  assert.equal(stableFrames, 2, `${name}: rendering did not settle`);
  await fs.writeFile(path.join(output, `${name}.png`), png);
  // A created canvas alone also occurs on startup failures. Require actual rendered content.
  assert.ok(png.length > 10_000, `${name}: blank or nearly blank output (${png.length} bytes)`);
}

try {
  browser = await chromium.launch({ headless: true });
  const modes = cdnBase ? ['cdn', 'cdn-unavailable'] : ['pages'];
  for (const mode of modes) {
    const context = await browser.newContext({ viewport: { width: 1280, height: 900 }, deviceScaleFactor: 1 });
    const page = await context.newPage();
    page.setDefaultTimeout(60_000);
    const errors = [];
    const responses = [];
    const allowedCdnFailure = (url) => mode === 'cdn-unavailable' && url.startsWith(cdnBase);
    page.on('pageerror', (error) => errors.push(error.message));
    page.on('requestfailed', (request) => {
      if (!allowedCdnFailure(request.url())) errors.push(`${request.url()}: ${request.failure()?.errorText}`);
    });
    page.on('response', (response) => {
      responses.push({ url: response.url(), status: response.status(), type: response.headers()['content-type'] });
      if (response.status() >= 400) errors.push(`${response.status()} ${response.url()}`);
    });
    if (cdnBase) {
      // Deterministic CDN mirror tests publicPath/CORS without depending on an external network.
      await context.route(`${cdnBase}**`, async (route) => {
        if (mode === 'cdn-unavailable') { await route.abort('failed'); return; }
        const file = await asset(decodeURIComponent(route.request().url().slice(cdnBase.length)));
        await route.fulfill({ status: 200, ...file, headers: { 'Access-Control-Allow-Origin': '*' } });
      });
    }
    try {
      await page.goto(`${origin}${prefix}`, { waitUntil: 'networkidle', timeout: 60_000 });
      await page.locator('canvas').waitFor({ state: 'visible' });
      assert.equal(await page.title(), 'Aurora UI Kit');
      await page.waitForFunction(() => document.documentElement.lang === 'ru');
      await snapshot(page, `${mode}-light-1280-ru`);
      await checkBrowserText(page, false);
      await checkDropdownText(page);
      await checkBrowserInput(page);

      // Compose paints its controls on a canvas; positions come from the gallery toolbar.
      // Verify the state through the real app's language/storage APIs after every click.
      await page.mouse.click(1003, 28); // EN
      await page.waitForFunction(() => document.documentElement.lang === 'en');
      await page.waitForFunction(() => localStorage.getItem('aurora.gallery.language') === 'en');
      await page.keyboard.press('Tab');
      await page.keyboard.press('Shift+Tab');
      await page.keyboard.press('Escape');
      await snapshot(page, `${mode}-light-1280-en`);

      await page.mouse.click(1232, 28); // Dark theme
      await page.waitForFunction(() => localStorage.getItem('aurora.gallery.theme') === 'dark');
      await snapshot(page, `${mode}-dark-1280-en`);
      await checkBrowserText(page, true);
      await page.setViewportSize({ width: 320, height: 900 });
      await snapshot(page, `${mode}-dark-320-en`);
      await page.setViewportSize({ width: 1280, height: 900 });
      await page.reload({ waitUntil: 'networkidle' });
      await page.waitForFunction(() => document.documentElement.lang === 'en');
      await snapshot(page, `${mode}-reload`);

      const wasm = responses.filter((r) => new URL(r.url).pathname.endsWith('.wasm') && r.status === 200);
      assert.ok(new Set(wasm.map((r) => r.url)).size >= 2, 'Both app and Skiko Wasm must load');
      assert.ok(wasm.every((r) => r.type?.startsWith('application/wasm')), 'Wasm MIME must support streaming');
      assert.ok(responses.some((r) => new URL(r.url).pathname.includes('/composeResources/')), 'Compose resources must load');
      if (mode === 'cdn-unavailable') {
        assert.ok(responses.some((r) => r.url === `${origin}${prefix}webApp.js`), 'Local script fallback must run');
        assert.ok(wasm.every((r) => r.url.startsWith(origin)), 'Fallback must load local Wasm');
      }
      assert.deepEqual(errors, [], 'Browser runtime/network errors');
      results.push({ mode, status: 'passed', wasm: [...new Set(wasm.map((r) => r.url))], requests: responses.length });
      console.log(`PASS ${mode}: subpath, Wasm MIME, resources, language, theme, resize, reload${mode === 'cdn-unavailable' ? ', script fallback' : ''}`);
    } catch (error) {
      await page.screenshot({ path: path.join(output, `${mode}-failure.png`) }).catch(() => {});
      results.push({ mode, status: 'failed', error: error.message, errors });
      throw error;
    } finally {
      await context.close();
    }
  }
} finally {
  await browser?.close();
  await new Promise((resolve) => server.close(resolve));
  await fs.writeFile(path.join(output, 'results.json'), JSON.stringify(results, null, 2) + '\n');
}
