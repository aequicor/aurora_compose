import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, openCatalogChat, paint, serveDistribution } from './distribution.mjs';

// Exercise real pointer paths across the Compose canvas and popup roots. The JVM
// test clock separately checks every transition at deterministic frame times.
const targets = process.argv.length > 2 ? process.argv.slice(2) : ['js', 'wasmJs'];
const browser = await chromium.launch({headless: true});

async function check(target) {
  assert.ok(['js', 'wasmJs'].includes(target));
  const prefix = '/aurora_compose/';
  const folder = path.resolve('build/reports/agent-chat-web', target, 'hover');
  await fs.mkdir(folder, {recursive: true});
  const {origin, server} = await serveDistribution(
    path.resolve('webApp/build/dist', target, 'productionExecutable'), prefix);
  const page = await browser.newPage({viewport: {width: 1280, height: 980}, deviceScaleFactor: 1, colorScheme: 'light'});
  page.setDefaultTimeout(8000);
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  const id = key => page.locator('#' + key);
  const menu = id('chat-action-menu');
  const label = text => page.getByText(text, {exact: true});
  const bounds = async control => {
    await control.waitFor();
    const box = await control.boundingBox();
    assert.ok(box);
    return box;
  };
  const settle = async (ms = 410) => {
    await page.waitForTimeout(ms);
    await paint(page);
  };
  const shot = async key => {
    await paint(page);
    await page.screenshot({path: path.join(folder, key + '.png')});
  };
  const move = async (control, steps = 8) => {
    const box = await bounds(control);
    await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2, {steps});
    await paint(page);
  };
  const away = async () => {
    const chat = await bounds(id('agent-chat'));
    await page.mouse.move(chat.x + 10, chat.y + chat.height / 2);
    await menu.waitFor({state: 'detached'});
  };
  const scenario = async index => {
    await clickCenter(page, id('preview-state'));
    const row = id('preview-state-option-' + index);
    await row.waitFor();
    await settle();
    await clickCenter(page, row);
    await row.waitFor({state: 'detached'});
    await settle();
  };
  const within = (inner, outer) => {
    for (const [pos, size] of [['x', 'width'], ['y', 'height']]) {
      assert.ok(inner[pos] >= outer[pos] - 1 && inner[pos] + inner[size] <= outer[pos] + outer[size] + 1,
        JSON.stringify({inner, outer}));
    }
  };

  try {
    await page.goto(origin + prefix, {waitUntil: 'networkidle', timeout: 60000});
    await openCatalogChat(page);
    // Compose can reuse a semantics node after its testTag is removed.
    // Check the live action and the painted pixels independently.
    const header = page.locator('#toggle-work-result[role="button"]');
    for (const key of ['result', 'question']) {
      const bubble = id('message-' + key);
      const badge = id('message-menu-' + key);
      const initial = await bounds(bubble);
      const button = await bounds(badge);
      const clip = {x: initial.x, y: initial.y - 32, width: initial.width, height: initial.height + 32};
      const before = await page.screenshot({clip});
      await move(badge, 1);
      await settle(820);
      assert.equal(await menu.count(), 0, 'A hidden badge must not admit a pointer');
      if (key === 'result') assert.equal(await header.count(), 0);
      await move(bubble);
      await settle(860);
      if (key === 'result') await header.waitFor();
      assert.deepEqual(await bounds(bubble), initial);
      assert.deepEqual(await bounds(badge), button);
      await shot(key + '-body');
      await move(badge, 16);
      await menu.waitFor();
      await settle();
      const panel = await bounds(menu);
      within(panel, await bounds(id('agent-chat')));
      within({x: button.x + button.width / 2, y: button.y + button.height / 2, width: 0, height: 0}, panel);
      await move(label('Копировать'));
      await settle();
      await shot(key + '-copy');
      if (key === 'result') {
        await move(label('Развернуть полностью'));
        await settle();
        await shot(key + '-expand');
      }
      assert.equal(await menu.count(), 1);
      await away();
      await header.waitFor({state: 'detached'});
      await settle();
      assert.deepEqual(await bounds(bubble), initial);
      assert.ok(before.equals(await page.screenshot({clip})), key + ' did not return to its original pixels');
    }

    await move(id('message-result'));
    await header.waitFor();
    await settle();
    await move(header);
    await shot('header');
    const top = (await bounds(header)).y;
    await clickCenter(page, header);
    await settle();
    assert.match(await header.textContent(), /1 этап/);
    assert.match(await id('step-compile').textContent(), /4 вызова/);
    await clickCenter(page, id('step-compile'));
    await settle();
    const tool = id('tool-compile');
    const initial = await bounds(tool);
    const rest = await page.screenshot({clip: initial});
    await move(tool);
    await settle();
    // The web accessibility bridge merges status into the row button.
    await page.getByRole('button', {name: /gradlew :androidApp:assembleDebug.*Готово/}).waitFor();
    assert.ok(!rest.equals(await page.screenshot({clip: initial})), 'The status must become visible');
    assert.deepEqual(await bounds(tool), initial);
    await shot('status');
    await move(id('step-compile'));
    await settle();
    assert.ok(rest.equals(await page.screenshot({clip: initial})), 'The status must disappear');
    await move(id('tool-test'));
    await page.getByRole('button', {name: /gradlew :desktopApp:test.*Готово/}).waitFor();
    await clickCenter(page, id('tool-test'));
    await settle();
    await move(id('copy-output-test'));
    await label('Копировать вывод').waitFor();
    await shot('output');
    await away();
    await label('Копировать вывод').waitFor({state: 'detached'});
    await clickCenter(page, header);
    await settle();
    assert.equal((await bounds(header)).y, top);

    // Web changes the font grade when switching themes. The text can
    // advance differently even though its outer paragraph remains 576 px.
    // The first click after switching must not correct a stale time position.
    await away();
    await header.waitFor({state: 'detached'});
    for (const theme of ['Тёмная тема', 'Светлая тема']) {
      await clickCenter(page, page.getByRole('radio', {name: theme}).first());
      await settle(720);
      await away();
      await settle();
      const entry = id('message-result');
      const first = await bounds(entry);
      const clip = {x: first.x - 2, y: first.y - 1, width: first.width + 10, height: first.height + 2};
      const pixels = await page.screenshot({clip});
      await move(entry);
      await header.waitFor();
      await settle();
      await clickCenter(page, header);
      await id('step-compile').waitFor();
      await settle();
      await clickCenter(page, header);
      await id('step-compile').waitFor({state: 'detached'});
      await away();
      await header.waitFor({state: 'detached'});
      await settle();
      assert.deepEqual(await bounds(entry), first);
      assert.ok(pixels.equals(await page.screenshot({clip})), theme + ' changed the time on first click');
    }

    await scenario(3);
    const quote = id('quote-card');
    const card = await bounds(quote);
    await move(quote);
    await settle();
    assert.deepEqual(await bounds(quote), card);
    await shot('quote');
    await scenario(4);
    for (const [key, tooltip] of [['preview-file-chart', 'Просмотр Results.png'], ['save-file-report', 'Сохранить файл Release.md']]) {
      const control = id(key);
      const original = await bounds(control);
      await move(control);
      await label(tooltip).waitFor();
      assert.deepEqual(await bounds(control), original);
      await shot(key);
      await away();
      await label(tooltip).waitFor({state: 'detached'});
    }
    // Keyboard activation is distinct from pointer hover. Start with the
    // pointer in the popup's outer padding and verify actual painted rows.
    await scenario(0);
    const rect = await bounds(id('message-result'));
    await page.mouse.click(rect.x + 112, rect.y + 20, {button: 'right'});
    await menu.waitFor();
    await settle();
    const panel = await bounds(menu);
    async function rowFill(title) {
      const pos = await bounds(label(title));
      const clip = {x: panel.x + 8, y: Math.floor(pos.y + pos.height / 2) - 3, width: 3, height: 6};
      return page.screenshot({clip});
    }
    const idle = await rowFill('Ответить');
    assert.ok(idle.equals(await rowFill('Копировать текст')));
    for (const [key, first] of [['ArrowDown', false], ['Home', true], ['End', false], ['ArrowUp', true]]) {
      await page.keyboard.press(key);
      await settle(245);
      assert.equal(idle.equals(await rowFill('Ответить')), !first, key + ' reply');
      assert.equal(idle.equals(await rowFill('Копировать текст')), first, key + ' copy');
      assert.deepEqual(await bounds(menu), panel);
      await shot('keyboard-' + key);
    }
    await page.keyboard.press('Enter');
    await menu.waitFor({state: 'detached'});
    // Reply pins a source above the input. Quoting a selected fragment
    // inserts a separate inline object (exercised by message-actions.mjs).
    const composer = id('chat-composer');
    const reply = composer.locator('#chat-reply');
    await reply.waitFor();
    await settle();
    const link = reply.locator('#reply-follow');
    assert.match(await link.textContent(), /^В ответ Агент\nГотовы два из трёх этапов/u);
    await reply.locator('#reply-remove').waitFor();
    assert.equal(await composer.locator('#quote-card').count(), 0);
    const pinned = await bounds(reply);
    assert.ok(Math.abs(pinned.y - (await bounds(composer)).y - 5) <= 1);
    const backingField = page.locator('.compose-backing-field:focus');
    await backingField.waitFor({state: 'attached'});
    await shot('keyboard-reply');
    await page.keyboard.insertText('Ответ с клавиатуры');
    await settle();
    assert.equal(await composer.locator('#chat-input').textContent(), 'Ответ с клавиатуры');
    assert.deepEqual(await bounds(reply), pinned);
    assert.deepEqual(errors, []);
    for (const file of ['failure.png', 'failure.txt']) await fs.rm(path.join(folder, file), {force: true});
    console.log('PASS', target, 'incoming/outgoing hover, panel bounds, header, status, output, font grade, quote, file tooltips, keyboard selection and Enter');
  } catch (error) {
    await shot('failure').catch(() => {});
    await fs.writeFile(path.join(folder, 'failure.txt'), await page.locator('body').ariaSnapshot());
    throw error;
  } finally {
    await page.close();
    await new Promise(done => server.close(done));
  }
}

try {
  for (const target of targets) await check(target);
} finally {
  await browser.close();
}
