import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium} from 'playwright';
import {serveDistribution} from './distribution.mjs';

const browser = await chromium.launch({headless: true});
const suites = process.argv.slice(2);
if (!suites.length) throw Error('Specify at least one AuroraLogin checkout');

async function run(app, name, target, width) {
  const build = path.resolve(app, 'ui/build');
  const out = path.join(build, 'browser', target + '-' + width);
  await fs.mkdir(out, {recursive: true});
  const prefix = '/login/';
  const {origin, server} = await serveDistribution(path.join(build, 'dist', target, 'productionExecutable'), prefix);
  const page = await browser.newPage({viewport: {width, height: 720}, colorScheme: 'light', deviceScaleFactor: 1});
  page.setDefaultTimeout(12000);
  const faults = [];
  page.on('pageerror', e => faults.push(String(e)));
  page.on('response', response => { if (response.status() >= 400) faults.push(response.url()); });
  const samplePassword = 'demo';
  const snap = () => page.locator('body').ariaSnapshot();
  const diagnostics = async () => (await snap()).replaceAll(samplePassword, '[redacted]');
  async function waitFor(text) {
    const start = Date.now();
    while (!(await snap()).includes(text)) {
      assert.ok(Date.now() - start < 8000, 'Missing ' + text + ' in ' + await diagnostics());
      await page.waitForTimeout(60);
    }
    await page.waitForTimeout(250);
  }
  async function save(stage) {
    await page.screenshot({path: path.join(out, stage + '.png')});
    await fs.writeFile(path.join(out, stage + '.txt'), await diagnostics() + '\n');
  }
  async function hit(target, input = false) {
    const box = await target.boundingBox();
    assert.ok(box, 'Missing control');
    assert.ok(box.x >= -1 && box.x + box.width <= width + 1, 'Horizontal clipping');
    await page.mouse.click(box.x + (input ? 12 : box.width / 2), box.y + box.height / 2);
    await page.waitForTimeout(120);
  }
  try {
    await page.goto(origin + prefix);
    await page.locator('canvas').waitFor();
    await waitFor('Войти');
    await page.evaluate(() => document.fonts.ready);
    await page.waitForTimeout(250);
    await save('initial');
    const editors = page.getByRole('textbox');
    const button = page.getByRole('button', {name: 'Войти', exact: true});
    assert.equal(await editors.count(), name === 'coexist' ? 3 : 2);
    if (name === 'coexist') {
      await hit(editors.nth(2), true);
      await page.keyboard.insertText('Laptop');
      await waitFor('Laptop');
    }
    await hit(button);
    await waitFor('Введите имя');
    await save('name-error');
    await hit(editors.first(), true);
    await page.keyboard.insertText('Ada');
    await waitFor('Ada');
    await hit(button);
    await waitFor('Введите пароль');
    await save('password-error');
    await hit(editors.nth(1), true);
    await page.keyboard.insertText(samplePassword);
    await page.waitForTimeout(260);
    await save('ready');
    await hit(button);
    await waitFor('Кабинет');
    assert.match(await snap(), /Ada/);
    await save('destination');
    await hit(page.getByRole('button', {name: 'Выйти', exact: true}));
    await waitFor('Войти');
    await save('returned');
    // The browser only exposes Compose's native editing input while focused.
    await hit(editors.first(), true);
    await waitFor('Ada');
    await hit(button);
    await waitFor('Введите пароль');
    assert.deepEqual(faults, []);
    console.log('PASS', name, target, width);
  } catch (error) {
    await save('failure');
    console.error('FAIL', name, target, width, error, faults, await diagnostics());
    process.exitCode = 1;
  } finally {
    await page.close();
    server.close();
  }
}

try {
  for (const app of suites) {
    const name = await fs.readFile(path.resolve(app, '.aurora/mode'), 'utf8').then(v => v.trim(), () => 'material');
    for (const target of ['js', 'wasmJs']) {
      for (const width of [320, 1280]) await run(app, name, target, width);
    }
  }
} finally {
  await browser.close();
}
