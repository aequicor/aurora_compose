import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, openCatalogChat, paint, serveDistribution } from './distribution.mjs';

const targets = process.argv.length > 2 ? process.argv.slice(2) : ['js', 'wasmJs'];
const prefix = '/aurora_compose/';
const browser = await chromium.launch({ headless: true });

async function check(target) {
  const { origin, server } = await serveDistribution(
    path.resolve('webApp/build/dist', target, 'productionExecutable'), prefix);
  const folder = path.resolve('build/reports/agent-chat-web', target, 'message-actions');
  await fs.mkdir(folder, { recursive: true });
  const page = await browser.newPage({ viewport: { width: 1366, height: 1160 }, deviceScaleFactor: 1 });
  const failures = [];
  page.on('pageerror', error => failures.push(error.message));
  page.setDefaultTimeout(7000);
  // Inspect the payload provided to the browser without touching the user's clipboard.
  await page.addInitScript(() => {
    window.copies = [];
    Object.defineProperty(navigator, 'clipboard', { configurable: true, value: {
      writeText: async text => { window.copies.push({ 'text/plain': text }); },
      write: async items => {
        for (const item of items) {
          const entry = {};
          for (const type of item.types) entry[type] = await (await item.getType(type)).text();
          window.copies.push(entry);
        }
      }
    } });
  });
  const id = key => page.locator('#' + key).first();
  const menu = id('chat-action-menu');
  const option = text => menu.getByText(text, { exact: true });
  const wait = async (ms = 420) => { await page.waitForTimeout(ms); await paint(page); };
  const shot = name => page.screenshot({ path: path.join(folder, name + '.png') });
  async function box(node) {
    await node.waitFor();
    const bounds = await node.boundingBox();
    assert.ok(bounds?.width > 0 && bounds?.height > 0, 'missing bounds for ' + node);
    return bounds;
  }
  const click = async node => { await node.waitFor(); await clickCenter(page, node); await wait(); };
  async function hoverMenu() {
    const body = await box(id('message-result'));
    await page.mouse.move(body.x + 50, body.y + 24, {steps: 5});
    await wait(830);
    const button = await box(id('message-menu-result'));
    await page.mouse.move(button.x + button.width/2, button.y + button.height/2, {steps: 14});
    await menu.waitFor();
    await wait();
  }
  async function context(node,x=23,y=10) {
    const rect = await box(node);
    await page.mouse.click(rect.x+x,rect.y+y,{button:'right'});
    await menu.waitFor();
    await wait();
    const popup = await box(menu);
    assert.ok(popup.x >= 0 && popup.y >= 0 && popup.x+popup.width <= page.viewportSize().width &&
      popup.y+popup.height <= page.viewportSize().height, JSON.stringify(popup));
  }
  async function close() {
    await page.keyboard.press('Escape');
    await menu.waitFor({state:'detached'});
    await wait();
  }
  try {
    await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
    await openCatalogChat(page);
    await click(page.getByRole('button',{name:'Развернуть экран',exact:true}).first());
    await page.getByRole('button',{name:'К документации',exact:true}).waitFor();
    await wait();
    await hoverMenu();
    await option('Развернуть полностью').waitFor();
    assert.equal(await option('Цитировать').count(), 0);
    await shot('badge');
    await click(option('Развернуть полностью'));
    await id('tool-output-test').waitFor();
    await id('tool-output-inspect').waitFor();
    await wait();
    await shot('all');
    // The first output can be shorter than a full line of log text. A
    // fixed y below its bottom would open the step menu between blocks.
    const output = id('tool-output-test');
    const outputBounds = await box(output);
    await context(output, outputBounds.width / 2, outputBounds.height / 2);
    await option('Свернуть инструмент').waitFor();
    assert.equal(await option('Свернуть этап').count(), 0);
    await shot('output');
    await click(option('Свернуть инструмент'));
    await id('tool-output-test').waitFor({state:'detached'});
    await id('tool-output-inspect').waitFor();
    await context(id('step-compile'));
    await click(option('Свернуть этап'));
    await id('tool-inspect').waitFor({state:'detached'});
    await context(id('toggle-work-result'));
    await click(option('Свернуть ход работы'));
    await id('step-compile').waitFor({state:'detached'});
    const text = id('message-text-result');
    await context(text);
    await option('Копировать текст').waitFor();
    await option('Ответить').waitFor();
    assert.equal(await option('Цитировать').count(), 0);
    await shot('context');
    await click(option('Копировать текст'));
    await page.waitForFunction(() => window.copies.length === 1);
    const copy = await page.evaluate(() => window.copies[0]);
    assert.ok(copy['text/plain'].includes('два из трёх') && !copy['text/plain'].includes('**'));
    assert.match(copy['text/html'], /<strong>два из трёх<[/]strong>/);
    const rect = await box(text);
    await page.mouse.move(rect.x+2,rect.y+12);
    await page.mouse.down();
    await page.mouse.move(rect.x+129,rect.y+12,{steps:12});
    await page.mouse.up();
    await wait();
    await context(text,37,12);
    await option('Цитировать').waitFor();
    await option('Копировать выделенное').waitFor();
    await shot('selection');
    await click(option('Цитировать'));
    await id('quote-card').waitFor({state:'attached'});
    await page.locator('.compose-backing-field:focus').waitFor({ state: 'attached' });
    await page.keyboard.insertText('Draft after selection');
    await id('chat-input').filter({hasText:'Draft after selection'}).waitFor();
    await wait();
    await shot('quote');
    await context(id('message-question'));
    await close();
    await page.setViewportSize({width:320,height:940});
    await wait(800);
    await id('chat-input').filter({hasText:'Draft after selection'}).waitFor();
    await shot('narrow');
    assert.deepEqual(failures, []);
    for (const f of ['failure.png','failure.txt']) await fs.rm(path.join(folder,f),{force:true});
    console.log('PASS',target,'whole history, nested actions, selection, Markdown/HTML, quote, focus, resize');
  } catch (error) {
    await shot('failure').catch(()=>{});
    await fs.writeFile(path.join(folder,'failure.txt'),await page.locator('body').ariaSnapshot());
    console.error('FAIL',target,error,failures);
    process.exitCode=1;
  } finally {
    await page.close();
    await new Promise(done=>server.close(done));
  }
}
try { for (const target of targets) await check(target); } finally { await browser.close(); }
