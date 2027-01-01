import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, openCatalogChat, paint, serveDistribution } from './distribution.mjs';

const browser = await chromium.launch({ headless: true });
const target = process.argv[2] ?? 'wasmJs';
const prefix = '/aurora_compose/';
const { origin, server } = await serveDistribution(
  path.resolve('webApp/build/dist', target, 'productionExecutable'), prefix);
const out = path.resolve('build/reports/agent-chat-web', target, 'pointer');
await fs.mkdir(out, {recursive: true});
const page = await browser.newPage({viewport: {width: 1280, height: 980}, deviceScaleFactor: 1,
  colorScheme: 'light', hasTouch: true});
const id = key => page.locator('#' + key);
const errors = [];
page.on('pageerror', error => errors.push(String(error)));
page.setDefaultTimeout(6000);

async function center(control) {
  await control.waitFor();
  const b = await control.boundingBox();
  return {x: b.x + b.width/2, y: b.y + b.height/2};
}
async function move(control) {
  const point = await center(control);
  await page.mouse.move(point.x, point.y, {steps: 8});
  await paint(page);
}
async function shot(key) {
  await paint(page);
  await page.screenshot({path:path.join(out, key + '.png')});
}
async function settle() { await page.waitForTimeout(445); await paint(page); }

try {
  await page.goto(origin + prefix, {waitUntil: 'networkidle', timeout: 60000});
  await openCatalogChat(page);
  const agent = id('message-result');
  const history = id('toggle-work-result');
  const badge = id('message-menu-result');
  const menu = id('chat-action-menu');
  await move(agent);
  await history.waitFor();
  await settle();
  await shot('hover');
  await move(badge);
  await menu.waitFor();
  await settle();
  // The message badge offers whole-message actions. Quoting requires selected text.
  const expand = page.getByText('Развернуть полностью', {exact:true});
  await move(expand);
  assert.equal(await page.getByText('Цитировать', {exact:true}).count(), 0);
  await settle();
  await menu.waitFor();
  await shot('menu');
  await page.mouse.move(1258, 540, {steps: 13});
  await menu.waitFor({state:'detached'});
  await move(agent);
  await history.waitFor();
  await settle();
  await clickCenter(page, history);
  await page.waitForTimeout(75);
  await shot('during');
  await id('step-compile').waitFor();
  await settle();
  await shot('expanded');
  await clickCenter(page, history);
  await id('step-compile').waitFor({state:'detached'});
  await settle();
  assert.equal(await id('chat-format').count(), 0);
  await clickCenter(page, id('chat-editor-viewport'));
  await page.locator('.compose-backing-field:focus').waitFor({state:'attached'});
  await page.keyboard.insertText('Selection');
  await id('chat-input').filter({hasText:'Selection'}).waitFor();
  await paint(page);
  await page.keyboard.press('Control+a');
  await page.waitForFunction(() => String(getSelection()) === 'Selection');
  await id('chat-format').waitFor();
  await clickCenter(page, id('chat-format'));
  await menu.waitFor();
  await settle();
  await page.mouse.click(1218, 590);
  await menu.waitFor({state:'detached'});

  const cdp = await page.context().newCDPSession(page);
  const p = await center(id('chat-input'));
  for (const type of ['mouseMoved', 'mousePressed', 'mouseReleased']) {
    const held = type === 'mousePressed';
    await cdp.send('Input.dispatchMouseEvent', {type, ...p, pointerType:'pen',
      button: type === 'mouseMoved' ? 'none' : 'left', buttons: held ? 1 : 0,
      clickCount: type === 'mouseMoved' ? 0 : 1, force: held ? 0.5 : 0});
    if (held) await shot('pen-down');
  }
  await page.locator('.compose-backing-field:focus').waitFor({state:'attached'});
  await page.keyboard.insertText('Pen input');
  await id('chat-input').filter({hasText:'Pen input'}).waitFor();
  await shot('pen-up');
  await page.keyboard.press('Control+a');
  await id('chat-format').waitFor();
  const format = await center(id('chat-format'));
  await page.touchscreen.tap(format.x, format.y);
  await menu.waitFor();
  await settle();
  await page.keyboard.press('Escape');
  await menu.waitFor({state:'detached'});
  await id('chat-input').filter({hasText:'Pen input'}).waitFor();
  assert.deepEqual(errors, []);
  for (const file of ['failure.png', 'failure.txt']) await fs.rm(path.join(out, file), {force: true});
  console.log('PASS', target, 'mouse hover and leave, badge to menu, expand, outside click, pen, text input, touch, Escape');
} catch (error) {
  await shot('failure');
  await fs.writeFile(path.join(out,'failure.txt'), await page.locator('body').ariaSnapshot());
  throw error;
} finally {
  await browser.close();
  await new Promise(resolve => server.close(resolve));
}
