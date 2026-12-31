import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { serveDistribution, paint, clickCenter, openCatalogChat } from './distribution.mjs';

const root = 'desktopApp/build/visual-gate/agent-chat/islands';
const target = process.argv[2] || 'wasmJs';
const pass = process.argv[3] || 'local';
const out = path.join(root, 'web-' + pass + '-' + target);
await fs.mkdir(out, { recursive: true });
const prefix = '/aurora_compose/';
const dist = path.resolve('webApp/build/dist', target, 'productionExecutable');
const { origin, server } = await serveDistribution(dist, prefix);
const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({ viewport: { width: 1280, height: 980 }, deviceScaleFactor: 1, colorScheme: 'light' });
page.setDefaultTimeout(9000);
const id = name => page.locator('#' + name);
const settle = async () => { await page.waitForTimeout(470); await paint(page); };
const click = async element => {
  await element.waitFor({ state: 'visible' });
  await paint(page);
  await clickCenter(page, element);
  await settle();
};
const errors = [];
page.on('pageerror', error => errors.push(String(error)));

async function frame(name) {
  await page.evaluate(() => document.fonts.ready);
  await settle();
  const measure = await page.evaluate(() => {
    // Compose draws the actual glyphs into the canvas. These DOM nodes are accessibility
    // bounds. Save their styles for inspection, but use the PNG for all visible metrics.
    const nodes = {};
    const properties = ['fontFamily', 'fontWeight', 'fontSize', 'letterSpacing', 'lineHeight',
      'color', 'backgroundColor', 'border', 'borderRadius', 'boxShadow', 'boxSizing'];
    const roots = [document];
    for (const root of roots) {
      for (const el of root.querySelectorAll('*')) if (el.shadowRoot) roots.push(el.shadowRoot);
    }
    for (const root of roots) for (const node of root.querySelectorAll('canvas, [id^=chat-], [id^=message-], #agent-chat, #chat-action-menu *')) {
      const style = getComputedStyle(node);
      const bounds = node.getBoundingClientRect();
      nodes[node.id || node.tagName + Object.keys(nodes).length] = {
        bounds: bounds.toJSON(),
        styles: Object.fromEntries(properties.map(k => [k, style[k]])),
        label: node.getAttribute('aria-label'),
        text: node.childElementCount ? null : node.innerText
      };
    }
    return { dpr: devicePixelRatio, scale: visualViewport.scale, fonts: [...document.fonts].map(f => [f.family, f.status]),
      background: getComputedStyle(document.body).backgroundColor, nodes };
  });
  assert.equal(measure.dpr, 1);
  assert.equal(measure.scale, 1);
  assert.ok(measure.nodes['chat-input'], Object.keys(measure.nodes).join());
  assert.ok(measure.nodes['chat-settings']);
  await fs.writeFile(path.join(out, name + '.json'), JSON.stringify(measure, null, 2) + '\n');
  await page.screenshot({ path: path.join(out, name + '.png'), fullPage: true });
}

async function checkLongMenu(name) {
  const panel = id('chat-action-menu');
  const bounds = await panel.boundingBox();
  assert.equal(bounds.height, 328, 'Ten single-line commands and two 4 dp gutters');
  async function verify(first, last, label) {
    await settle();
    const frameBounds = await panel.boundingBox();
    const a = await panel.getByText(first, { exact: true }).boundingBox();
    const b = await panel.getByText(last, { exact: true }).boundingBox();
    assert.deepEqual(frameBounds, bounds, 'Panel moved while scrolling');
    assert.ok(a && b, label + ' bounds');
    assert.equal(a.height, 32);
    assert.equal(b.height, 32);
    assert.equal(a.y - bounds.y, 4, label + ' top');
    assert.equal(bounds.y + bounds.height - (b.y + b.height), 4, label + ' bottom');
    await frame(name + label);
  }
  for (let i = 0; i < 5; i++) {
    await page.keyboard.press('End');
    await page.waitForTimeout(65);
    await page.keyboard.press('Home');
    await page.waitForTimeout(65);
  }
  await page.keyboard.press('End');
  await verify('Цитата Markdown', 'Повторить правку', 'end');
  await page.keyboard.press('Home');
  await verify('Полужирный', 'Цитата Markdown', 'home');
  await page.mouse.move(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
  await page.mouse.wheel(0, 1100);
  await verify('Цитата Markdown', 'Повторить правку', 'wheel');
}

try {
  await page.goto(origin + prefix, { waitUntil: 'networkidle', timeout: 60000 });
  await click(page.getByRole('radio', { name: 'Светлая тема' }).first());
  await openCatalogChat(page);
  for (const palette of ['Classic', 'Monochrome']) {
    await click(id('palette-menu'));
    await click(id('palette-' + palette));
    const name = palette === 'Classic' ? 'web-' : 'mono-';
    await page.mouse.move(2, 3);
    await frame(name + 'open');
    const b = await id('chat-settings').boundingBox();
    await page.mouse.move(b.x + b.width / 2, b.y + b.height / 2);
    await frame(name + 'hover');
    assert.equal(await id('chat-format').count(), 0);
    await click(id('chat-input'));
    await page.keyboard.insertText('Aurora');
    await page.keyboard.press('Control+a');
    await click(id('chat-format'));
    await id('chat-action-menu').waitFor();
    await frame(name + 'share');
    if (!process.argv.includes('--reference')) await checkLongMenu(name);
    await page.keyboard.press('Escape');
    await id('chat-action-menu').waitFor({ state: 'detached' });
    await page.keyboard.press('Control+a');
    await page.keyboard.press('Backspace');
  }
  assert.deepEqual(errors, []);
  console.log('Islands captured at 100%, ' + target + ', ' + out);
} catch (error) {
  await fs.writeFile(path.join(out, 'semantics.txt'), await page.locator('body').ariaSnapshot());
  throw error;
} finally {
  await browser.close();
  await new Promise(resolve => server.close(resolve));
}
