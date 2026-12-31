import assert from 'node:assert/strict';
import {randomBytes} from 'node:crypto';
import path from 'node:path';
import {chromium} from 'playwright';
import {paint, serveDistribution} from './distribution.mjs';

// Run against the full Aurora Login fixture after building both browser distributions.
// Only report the check and its outcome. Never dump the tree or save credentials.
const app = process.argv[2];
if (!app) throw Error('Specify the Aurora Login fixture directory');
const browser = await chromium.launch({headless: true});

async function verify(target, width) {
  const dist = path.resolve(app, 'ui/build/dist', target, 'productionExecutable');
  const {origin, server} = await serveDistribution(dist, '/login/');
  const page = await browser.newPage({viewport: {width, height: 680}, deviceScaleFactor: 1});
  page.setDefaultTimeout(10000);
  const cdp = await page.context().newCDPSession(page);
  const secret = randomBytes(6).toString('hex');
  const replacement = randomBytes(6).toString('hex');
  const composition = randomBytes(4).toString('hex');
  const markers = [secret, replacement, replacement.slice(0, -1), composition];
  const login = page.getByRole('textbox', {name: 'Имя', exact: true});
  const password = page.getByRole('textbox', {name: 'Пароль', exact: true});
  const show = page.getByRole('button', {name: 'Показать пароль', exact: true});
  const hide = page.getByRole('button', {name: 'Скрыть пароль', exact: true});
  let stage = 'initial';

  async function click(locator, editor = false) {
    const box = await locator.boundingBox();
    assert.ok(box);
    await page.mouse.click(box.x + (editor ? 15 : box.width / 2), box.y + box.height / 2);
    await paint(page);
    await paint(page);
  }
  async function exposedNodes() {
    const {nodes} = await cdp.send('Accessibility.getFullAXTree');
    const exposed = nodes.filter(n => !n.ignored);
    const contents = exposed.flatMap(n => [n.name?.value, n.description?.value, n.value?.value]);
    for (const value of markers) {
      assert.ok(!contents.some(text => typeof text === 'string' && text.includes(value)));
    }
    return exposed;
  }
  async function check(name, length) {
    stage = name;
    await paint(page);
    const deadline = Date.now() + 4000;
    while (true) {
      stage = name + ' / accessible value';
      const exposed = await exposedNodes();
      const fields = exposed.filter(n => n.role.value === 'textbox' && n.name?.value === 'Пароль');
      if (fields.length === 1 && (fields[0].value?.value ?? '') === '•'.repeat(length)) break;
      stage = name + ' / labelled masked field';
      assert.ok(Date.now() < deadline);
      await paint(page);
    }
    const snapshot = await page.locator('body').ariaSnapshot();
    stage = name + ' / DOM snapshot';
    for (const value of markers) {
      assert.ok(!snapshot.includes(value));
    }
  }
  try {
    await page.goto(origin + '/login/');
    await password.waitFor();
    await page.evaluate(() => document.fonts.ready);
    await paint(page);
    await click(password, true);
    await page.keyboard.insertText(secret);
    await check('masked input', secret.length);
    await page.keyboard.press('ControlOrMeta+a');
    await paint(page);
    await page.keyboard.insertText(replacement);
    await check('same-length replacement', replacement.length);
    stage = 'blur';
    await click(login, true);
    await check('blur', replacement.length);
    stage = 'reveal and hide';
    await click(show);
    await hide.waitFor();
    await click(hide);
    await show.waitFor();
    await click(password, true);
    await check('refocus after remasking', replacement.length);
    await page.keyboard.press('End');
    await paint(page);
    await page.keyboard.press('Backspace');
    await check('delete', replacement.length - 1);
    stage = 'IME composition';
    await page.keyboard.press('ControlOrMeta+a');
    await paint(page);
    await cdp.send('Input.imeSetComposition', {
      text: composition, selectionStart: composition.length, selectionEnd: composition.length,
    });
    await paint(page);
    await exposedNodes();
    await page.keyboard.insertText(composition);
    await check('IME commit', composition.length);
    stage = 'submit';
    await click(login, true);
    await page.keyboard.insertText('Ada');
    await paint(page);
    await click(page.getByRole('button', {name: 'Войти', exact: true}));
    const logout = page.getByRole('button', {name: 'Выйти', exact: true});
    await logout.waitFor();
    stage = 'return';
    await click(logout);
    await password.waitFor();
    await click(password, true);
    await check('empty after logout', 0);
    console.log('PASS password privacy', target, width);
  } catch (error) {
    console.error('FAIL password privacy', target, width, stage, error.name);
    process.exitCode = 1;
  } finally {
    await page.close();
    server.close();
  }
}

try {
  for (const target of ['js', 'wasmJs']) {
    for (const width of [320, 640]) await verify(target, width);
  }
} finally {
  await browser.close();
}
