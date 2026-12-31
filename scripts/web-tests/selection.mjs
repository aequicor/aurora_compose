// Run after :webApp:jsBrowserDistribution and :webApp:wasmJsBrowserDistribution.
// node scripts/web-tests/selection.mjs [js|wasmJs]
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, paint, serveDistribution } from './distribution.mjs';

const out = path.resolve('build/reports/web-selection');
const targets = process.argv.length > 2 ? process.argv.slice(2) : ['js', 'wasmJs'];
const prefix = '/aurora_compose/';
const results = [];
await fs.mkdir(out, {recursive: true});

async function exercise(browser, platform) {
  assert.ok(['js', 'wasmJs'].includes(platform));
  const dist = path.resolve('webApp/build/dist', platform, 'productionExecutable');
  const {origin, server} = await serveDistribution(dist, prefix);
  const errors = [];
  const page = await browser.newPage({
    viewport: {width: 1280, height: 1100}, deviceScaleFactor: 1, colorScheme: 'light', hasTouch: true,
  });
  page.on('pageerror', error => errors.push(String(error)));
  const id = name => page.locator('#' + name).first();
  const wait = async (ms = 420) => { await page.waitForTimeout(ms); await paint(page); };
  const click = async node => { await node.waitFor(); await clickCenter(page, node); await wait(); };

  async function checkPreview(component, label, off, on, width, tone) {
    const row = id('live-preview').getByRole(component.toLowerCase(), {name: label, exact: true});
    const selector = id('preview-state');
    await click(page.getByRole('radio', {name: tone}).first());
    await page.setViewportSize({width, height: 1100});
    await wait(740);
    await row.waitFor();
    const frame = await row.boundingBox();
    const menu = await selector.boundingBox();
    assert.ok(frame.x >= 0 && frame.x + frame.width <= width && frame.height >= 32);
    const record = {component, platform, width, tone, frame, menu, states: []};
    results.push(record);
    const center = [frame.x + frame.width / 2, frame.y + frame.height / 2];

    async function check(name, value, enabled = true) {
      await wait();
      assert.deepEqual(await row.boundingBox(), frame, name);
      assert.deepEqual(await selector.boundingBox(), menu, name);
      const state = await row.getAttribute('aria-checked');
      assert.equal(state, value, name);
      assert.equal(await row.isEnabled(), enabled, name);
      record.states.push([name, state, await selector.textContent()]);
      const file = [platform, component, width, name].join('-') + '.png';
      return page.screenshot({clip: frame, path: path.join(out, file)});
    }

    await page.mouse.move(4, 4);
    const idle = await check('idle', 'false');
    await page.mouse.move(...center);
    const hover = await check('hover', 'false');
    assert.ok(!idle.equals(hover), component + ' has no hover feedback');
    await page.mouse.down();
    const held = await check('pressed', 'false');
    assert.ok(!hover.equals(held), component + ' has no press feedback');
    await page.mouse.up();
    await page.mouse.move(4, 4);
    await check('on', 'true');
    assert.equal(await selector.textContent(), on);
    await page.touchscreen.tap(...center);
    await check('touch', 'false');
    assert.equal(await selector.textContent(), off);
    if (component === 'Checkbox') {
      await click(id('edit-indeterminate'));
      await check('partial', 'mixed');
      await click(row);
      await check('all', 'true');
      await click(row);
      await check('restored', 'false');
    }
    await click(id('edit-enabled'));
    const locked = await check('disabled', 'false', false);
    await page.mouse.click(...center);
    assert.ok(locked.equals(await check('locked', 'false', false)), 'Disabled row reacted');
    await click(id('edit-enabled'));
    await page.mouse.move(4, 4);
    assert.ok(idle.equals(await check('re-enabled', 'false')), 'The original pixels did not return');
    console.log('PASS', platform, component, width, frame);
  }

  try {
    await page.goto(origin + prefix, {waitUntil: 'networkidle', timeout: 65000});
    await id('catalog-search').waitFor();
    await page.evaluate(() => document.fonts.ready);
    assert.equal(await page.evaluate(() => devicePixelRatio * visualViewport.scale), 1);
    page.setDefaultTimeout(6500);
    for (const [component, title, label, off, on] of [
      ['Switch', 'Переключатель', 'Автозапуск', 'Выключено', 'Включено'],
      ['Checkbox', 'Флажок', 'Включить файлы', 'Снят', 'Отмечен'],
    ]) {
      await click(id('catalog-search'));
      await page.keyboard.press('ControlOrMeta+a');
      await paint(page);
      await page.keyboard.insertText('Aurora' + component);
      await wait(510);
      await click(id('section-Components').getByRole('button', {name: title, exact: true}));
      await checkPreview(component, label, off, on, 1280, 'Светлая тема');
      await checkPreview(component, label, off, on, 320, 'Тёмная тема');
      await page.setViewportSize({width: 1280, height: 1100});
      await wait(720);
    }
    assert.deepEqual(errors, []);
  } catch (error) {
    await page.screenshot({path: path.join(out, platform + '-failure.png')});
    throw error;
  } finally {
    await page.close();
    await new Promise(done => server.close(done));
  }
}

const browser = await chromium.launch({headless: true});
try {
  for (const platform of targets) await exercise(browser, platform);
} finally {
  await browser.close();
  await fs.writeFile(path.join(out, 'states.json'), JSON.stringify(results, null, 2));
}
