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

// Compose exposes invisible semantics to screen readers. Use those bounds to
// inspect the actual pixels in the screenshot, including the editable glyphs.
async function measureInk(page, clip, rgb) {
  const png = await page.screenshot({ clip });
  return page.evaluate(async ({ encoded, rgb }) => {
    const bytes = Uint8Array.from(atob(encoded), c => c.charCodeAt(0));
    const bitmap = await createImageBitmap(new Blob([bytes], { type: 'image/png' }));
    const { width, height } = bitmap;
    const context = new OffscreenCanvas(width, height).getContext('2d');
    context.drawImage(bitmap, 0, 0);
    bitmap.close();
    const { data } = context.getImageData(0, 0, width, height);
    let solid = 0;
    let onWhite = 0;
    for (let i = 0; i < data.length; i += 4) {
      if (rgb.every((channel, c) => Math.abs(channel - data[i + c]) <= 8)) solid++;
      if (255 - data[i + 1] > (255 - rgb[1]) * 0.1) onWhite++;
    }
    return { solid, onWhite };
  }, { encoded: png.toString('base64'), rgb });
}

async function checkInk(page, clip, rgb, minPixels = 10) {
  // A popup's semantics can appear while its Compose fade is still in progress.
  let count;
  for (let attempt = 0; attempt < 12; attempt++) {
    count = (await measureInk(page, clip, rgb)).solid;
    if (count >= minPixels) return;
    await paint(page);
  }
  assert.fail(`Only ${count} ink pixels near ${rgb} in ${JSON.stringify(clip)}`);
}

async function checkReadingText(page) {
  const paragraph = page.locator('#component-description');
  await paragraph.waitFor();
  const clip = await paragraph.boundingBox();
  const { solid, onWhite } = await measureInk(page, clip, [34, 37, 43]);
  // Ignore white space. The previous soft rendering had about 27% full-ink
  // pixels in the Russian description at 1x. Leave room for glyph variation.
  assert.ok(solid / onWhite >= 0.35, `Low definition in the description: ${solid}/${onWhite}`);
}

async function checkCanvasText(page, dark) {
  const brand = page.getByText('Aurora UI Kit', { exact: true });
  await brand.waitFor();
  assert.equal(await page.locator('canvas').count(), 1);
  assert.equal(await page.locator('compose-component').evaluate(el => el.textContent.trim()), '',
    'Unexpected visible text outside the Compose canvas');
  assert.equal(await brand.evaluate(el => getComputedStyle(el.closest('[role="presentation"]')).opacity), '0');
  const clip = await brand.boundingBox();
  await checkInk(page, clip, dark ? [255, 255, 255] : [16, 17, 20], 100);
}

async function clickCenter(page, locator) {
  const { x, y, width, height } = await locator.boundingBox();
  await page.mouse.click(x + width / 2, y + height / 2);
}

async function checkDropdownText(page) {
  const brand = await page.getByText('Aurora UI Kit', { exact: true }).boundingBox();
  const before = await page.screenshot({ clip: brand });
  const item = page.getByRole('radio', { name: 'Все', exact: true });
  await clickCenter(page, page.locator('#preview-state'));
  await item.waitFor();
  await paint(page);
  assert.ok(before.equals(await page.screenshot({ clip: brand })), 'Opening the menu changed text behind it');
  const bounds = await item.boundingBox();
  await checkInk(page, { ...bounds, width: 68 }, [16, 17, 20]);
  await checkCanvasText(page, false);
  await page.keyboard.press('Escape');
  await item.waitFor({ state: 'detached' });
  await paint(page);
  assert.ok(before.equals(await page.screenshot({ clip: brand })), 'Closing the menu changed text behind it');
}

async function checkBrowserInput(page) {
  const search = page.locator('#catalog-search');
  await clickCenter(page, search);
  const backing = page.locator('.compose-backing-field:focus');
  await backing.waitFor({ state: 'attached' });
  assert.equal(await backing.evaluate(el => getComputedStyle(el).color), 'rgba(0, 0, 0, 0)');
  await paint(page);
  await page.keyboard.insertText('Aurora 42');
  await search.filter({ hasText: /^Aurora 42$/ }).waitFor();
  await paint(page);
  const field = await search.boundingBox();
  const centerY = field.y + field.height / 2;
  const canvas = page.locator('canvas');
  const cursor = () => canvas.evaluate(el => getComputedStyle(el).cursor);
  assert.equal(await cursor(), 'text');
  const clear = await page.getByRole('button', { name: 'Очистить', exact: true }).first().boundingBox();
  await page.mouse.move(clear.x + clear.width / 2, centerY);
  await paint(page);
  assert.equal(await cursor(), 'pointer');
  await backing.waitFor({ state: 'attached' });
  await page.mouse.move(105, centerY);
  await paint(page);
  assert.equal(await cursor(), 'text');
  await checkInk(page, { x: field.x + 36, y: field.y + 6, width: 60, height: field.height - 12 }, [16, 17, 20], 25);
  await page.keyboard.press('Shift+ArrowLeft');
  await paint(page);
  await page.keyboard.insertText('Я');
  await search.filter({ hasText: /^Aurora 4Я$/ }).waitFor();
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.press('Backspace');
  await search.filter({ hasText: /^$/ }).waitFor();

  const title = 'Текстовая область Material';
  await page.keyboard.insertText(title);
  const result = page.getByRole('button', { name: title, exact: true });
  await result.waitFor();
  await clickCenter(page, result);
  await page.locator('#toolbar-title').filter({ hasText: /\| MaterialTextArea$/ }).waitFor();
  const area = page.getByRole('textbox', { name: 'Описание', exact: true }).first();
  await area.waitFor();
  await clickCenter(page, area);
  await backing.waitFor({ state: 'attached' });
  await paint(page);
  await page.keyboard.insertText('Строка');
  await area.filter({ hasText: /^Строка$/ }).waitFor();
  await page.keyboard.press('Enter');
  await backing.filter({ hasText: /^Строка\n$/ }).waitFor({ state: 'attached' });
  await paint(page);
  await page.keyboard.insertText('Line 2');
  await area.filter({ hasText: /^Строка\nLine 2$/ }).waitFor();
  await paint(page);
  const { x, y } = await area.boundingBox();
  for (const top of [24, 48]) {
    await checkInk(page, { x: x + 16, y: y + top, width: 44, height: 24 }, [16, 21, 28]);
  }
  await page.reload({ waitUntil: 'networkidle' });
  await canvas.waitFor();
  await checkCanvasText(page, false);
}

async function checkFractionalScale(browser, deviceScaleFactor) {
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 }, deviceScaleFactor });
  try {
    await page.goto(`${origin}${prefix}`, { waitUntil: 'networkidle' });
    await checkCanvasText(page, false);
    // The sidebar stays at a fixed position. These widths exercise all
    // four possible quarter-pixel offsets of the backing buffer.
    const clip = { x: 12, y: 128, width: 240, height: 296 };
    const before = await page.screenshot({ clip });
    for (const delta of [1, 2, 3]) {
      await page.setViewportSize({ width: 1280 + delta, height: 900 + delta });
      await paint(page);
      const canvas = page.locator('canvas');
      const [dx, dy] = await canvas.evaluate(el => {
        const rect = el.getBoundingClientRect();
        return [rect.width * devicePixelRatio - el.width, rect.height * devicePixelRatio - el.height];
      });
      assert.ok(Math.abs(dx) < 0.05 && Math.abs(dy) < 0.05, `Canvas stretched at DPR ${deviceScaleFactor}`);
      const after = await page.screenshot({ clip });
      assert.ok(before.equals(after), `Sidebar resampled at DPR ${deviceScaleFactor}, width ${1280 + delta}`);
    }
    await checkPinchZoom(page);
  } finally {
    await page.close();
  }
}

async function checkPinchZoom(page) {
  const client = await page.context().newCDPSession(page);
  const brand = page.getByText('Aurora UI Kit', { exact: true });
  const canvas = page.locator('canvas');
  const initialWidth = await canvas.getAttribute('width');
  const zoom = async scale => {
    await client.send('Emulation.setPageScaleFactor', { pageScaleFactor: scale });
    await page.waitForFunction(s => Math.abs(visualViewport.scale - s) < 0.001, scale);
    await paint(page);
  };
  const originalClip = await brand.boundingBox();
  const before = await page.screenshot({ clip: originalClip });
  // This crosses the backing-resolution limit without changing the canvas size.
  await zoom(2);
  await zoom(3);
  const clip = await brand.boundingBox();
  const png = await page.screenshot();
  const { rows, repeats } = await page.evaluate(async ({ encoded, clip }) => {
    const bytes = Uint8Array.from(atob(encoded), c => c.charCodeAt(0));
    const bitmap = await createImageBitmap(new Blob([bytes], { type: 'image/png' }));
    // A full screenshot includes the visual zoom. The DOM bounds do not.
    const scale = devicePixelRatio * visualViewport.scale;
    const width = Math.round(clip.width * scale);
    const height = Math.round(clip.height * scale);
    const ctx = new OffscreenCanvas(width, height).getContext('2d');
    ctx.drawImage(bitmap, -Math.round(clip.x * scale), -Math.round(clip.y * scale));
    bitmap.close();
    const { data } = ctx.getImageData(0, 0, width, height);
    let rows = 0;
    let repeats = 0;
    const stride = width * 4;
    for (let i = stride; i < data.length; i += stride) {
      const row = data.subarray(i, i + stride);
      if (!row.some(v => v < 128)) continue;
      rows++;
      if (row.every((v, x) => v === data[i - stride + x])) repeats++;
    }
    return { rows, repeats };
  }, { encoded: png.toString('base64'), clip });
  assert.ok(rows > 20 && repeats === 0, `Pinch zoom repeated ${repeats} of ${rows} text rows`);
  await zoom(2);
  await zoom(1);
  // visualViewport.scale can settle before Compose restores the backing buffer.
  await page.locator(`canvas[width="${initialWidth}"]`).waitFor();
  await paint(page);
  assert.ok(before.equals(await page.screenshot({ clip: originalClip })), 'Text changed after resetting pinch zoom');
  await client.detach();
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
      await checkCanvasText(page, false);
      await checkReadingText(page);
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
      await checkCanvasText(page, true);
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
      for (const face of ['aurora_screen', 'aurora_screen_mono']) {
        assert.ok(responses.some(r => r.status === 200 && new URL(r.url).pathname.endsWith(`/font/${face}.ttf`)),
          `Missing Compose font ${face}`);
      }
      if (mode === 'pages') {
        for (const dpr of [1.25, 1.75]) await checkFractionalScale(browser, dpr);
      }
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
