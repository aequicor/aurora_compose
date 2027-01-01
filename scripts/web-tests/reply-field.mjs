// From the repository root on a built distribution, exercise the chat, the standalone example and the combined draft.
// node scripts/web-tests/reply-field.mjs final js [--catalog | --combined]
import {interceptDraftClipboard} from './draft-clipboard.mjs';
import {chromium} from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {clickCenter, openCatalogChat, paint, serveDistribution} from './distribution.mjs';
const [pass = 'local', target = 'js'] = process.argv.slice(2);
assert.match(pass, /^[\w-]+$/);
assert.ok(['js', 'wasmJs'].includes(target));
const standalone = process.argv.includes('--catalog');
const combined = process.argv.includes('--combined');
assert.ok(!(standalone && combined));
const base = path.resolve('desktopApp/build/visual-gate/ai-chat/reply');
const folder = path.join(base, pass + '-' + target + (standalone ? '-catalog' : combined ? '-combined' : ''));
await fs.mkdir(folder, {recursive: true});
const root = path.resolve('webApp/build/dist', target, 'productionExecutable');
const prefix = '/aurora_compose/';
const {origin, server} = await serveDistribution(root, prefix);
const browser = await chromium.launch({headless: true});
const page = await browser.newPage({
  viewport: standalone ? {width: 1660, height: 1090} : {width: 1326, height: 960},
  locale: 'ru-RU',
  colorScheme: 'light',
  deviceScaleFactor: 1,
});
const errors = [];
page.on('pageerror', (e) => errors.push(e.message));
page.setDefaultTimeout(7500);
const id = (name) => page.locator('#' + name).first();
const preview = id('live-preview');
const panel = standalone ? preview.locator('#chat-composer').first() : id('chat-composer');
const field = panel.locator('#chat-input').first();
const pause = async (ms = 440) => {
  await page.waitForTimeout(ms);
  await paint(page);
};
const box = async (node) => {
  await node.waitFor();
  const r = await node.boundingBox();
  assert.ok(r?.height && r?.width);
  return r;
};
const click = async (node) => {
  await node.waitFor();
  await clickCenter(page, node);
  await pause();
};
const menu = id('chat-action-menu');
const option = (text) => menu.getByText(text, {exact: true});
const move = async (node) => {
  const r = await box(node);
  await page.mouse.move(r.x + r.width / 2, r.y + r.height / 2, {steps: 9});
  await pause();
};
const readText = () =>
  page.locator('.compose-backing-field:focus').evaluate((el) => el.value ?? el.textContent);
const press = async (key) => {
  await page.keyboard.press(key);
  await pause(130);
};
const trace = [];
async function shot(name) {
  await pause(380);
  await page.screenshot({path: path.join(folder, name + '.png')});
  const data = await panel.evaluate((el) => {
    const fields = [
      'fontFamily',
      'fontWeight',
      'fontSize',
      'lineHeight',
      'letterSpacing',
      'color',
      'backgroundColor',
      'boxSizing',
      'border',
      'borderRadius',
      'boxShadow',
      'display',
    ];
    const nodes = [el, ...el.querySelectorAll('*')].map((n) => {
      const st = getComputedStyle(n);
      return {
        id: n.id,
        role: n.getAttribute('role'),
        name: n.getAttribute('aria-label'),
        text: n.childElementCount ? null : n.innerText,
        rect: n.getBoundingClientRect().toJSON(),
        style: Object.fromEntries(fields.map((f) => [f, st[f]])),
      };
    });
    return {
      nodes,
      scale: window.visualViewport.scale,
      dpr: devicePixelRatio,
      fonts: performance
        .getEntriesByType('resource')
        .map((r) => r.name.split('/').pop())
        .filter((f) => /ttf|woff/.test(f)),
    };
  });
  assert.equal(data.dpr * data.scale, 1);
  await fs.writeFile(path.join(folder, name + '.json'), JSON.stringify(data, null, 2));
  trace.push({
    name,
    nodes: data.nodes
      .filter((n) => n.id)
      .map((n) => [n.id, ...['x', 'y', 'width', 'height'].map((p) => n.rect[p])]),
  });
  console.log(name, JSON.stringify(trace.at(-1).nodes).slice(0, 420));
}
async function replyToAgent() {
  const r = await box(id('message-text-result'));
  await page.mouse.click(r.x + 22, r.y + 11, {button: 'right'});
  await option('Ответить').waitFor();
  await pause();
  await click(option('Ответить'));
  await menu.waitFor({state: 'detached'});
}
async function editMessage(suffix) {
  await move(id('message-' + suffix));
  await pause(770);
  await move(id('message-menu-' + suffix));
  await menu.waitFor();
  await click(option('Редактировать'));
  await menu.waitFor({state: 'detached'});
}

async function testCatalog() {
  await click(id('palette-menu'));
  await click(id('palette-Classic'));
  const search = id('catalog-search');
  await click(search);
  await page.keyboard.insertText('ChatReply');
  await pause();
  const row = id('section-Components').getByRole('button', {name: 'Ответ на сообщение', exact: true});
  await click(row);
  await panel.waitFor();
  await page.evaluate(() => document.fonts.ready);
  await page.mouse.move(2, 2);
  await pause(600);
  await shot('catalog-open');
  await fs.writeFile(path.join(folder, 'aria.txt'), await page.locator('body').ariaSnapshot());

  const jump = preview.locator('#reply-follow').first();
  const remove = preview.locator('#reply-remove').first();
  const draft = preview.locator('#chat-editor-viewport').first();
  const role = (name, role = 'button') => page.getByRole(role, {name, exact: true}).first();
  const selectState = async (name) => {
    await click(page.getByRole('button', {name: /^Состояние, /u}).first());
    const label = page.getByText(name, {exact: true}).last();
    await click(label);
    await pause(440);
  };
  const snapshot = async (name) => {
    await fs.writeFile(path.join(folder, name + '.txt'), await page.locator('body').ariaSnapshot());
    await page.screenshot({path: path.join(folder, name + '.png')});
  };
  assert.equal((await jump.textContent()).trim(), 'В ответ Лягушка\nУ меня то все замечательно');
  const box1 = await box(jump);
  const initialField = await box(draft);
  await move(jump);
  await shot('catalog-hover');
  assert.deepEqual(await box(jump), box1);
  await move(remove);
  await shot('catalog-close');
  assert.deepEqual(await box(jump), box1);
  await click(draft);
  await page.keyboard.insertText('Привет!');
  await pause();
  assert.equal(await readText(), 'Привет!');
  await click(jump);
  await snapshot('followed');

  const back = role('Назад');
  await click(back);
  await field.waitFor();
  assert.equal(await field.textContent(), 'Привет!');
  await click(remove);
  await jump.waitFor({state: 'detached'});
  assert.equal(await readText(), 'Привет!');
  await shot('after-return');
  assert.equal((await box(draft)).x, initialField.x);
  assert.equal((await box(draft)).width, initialField.width);
  await selectState('Правка');
  assert.match(await jump.textContent(), /^Редактирование сообщения\nУ меня то все замечательно$/u);
  assert.equal(await field.textContent(), 'У меня то все замечательно');
  await shot('catalog-edit');
  await selectState('Правка ответа');
  assert.match(await jump.textContent(), /^В ответ Лягушка\n/u);
  assert.equal(await field.textContent(), 'Рад это слышать');
  await preview.locator('#chat-edit-source').waitFor();
  await shot('catalog-edit-reply');
  await selectState('Отдельно');
  await snapshot('standalone');

  const toggle = (key) => click(role(key, 'switch'));
  await toggle('editing');
  assert.match(await jump.textContent(), /^Редактирование сообщения\n/u);
  await toggle('onFollow');
  assert.notEqual(await jump.getAttribute('role'), 'button');
  await click(jump);
  assert.equal(await back.count(), 0);
  await toggle('onRemove');
  await remove.waitFor({state: 'detached'});
  await snapshot('readonly');
  await toggle('editing');
  await toggle('onFollow');
  assert.equal(await jump.getAttribute('role'), 'button');
  await click(jump);
  await click(back);
  await toggle('onRemove');
  await click(remove);
  await jump.waitFor({state: 'detached'});
  await click(role('Сбросить'));
  await jump.waitFor();
  await click(role('Код'));
  await snapshot('code');
  assert.match(await page.locator('body').ariaSnapshot(), /AuroraPromptComposer\(state/);
  await click(role('Свойства'));
  await click(id('palette-menu'));
  await click(id('palette-Monochrome'));
  await click(role('Тёмная тема', 'radio'));
  await page.setViewportSize({width: 320, height: 860});
  await pause(750);
  await shot('catalog-narrow');
  const [p, s, c, t] = await Promise.all([panel, jump, remove, draft].map(box));
  assert.ok(p.x >= 0 && p.x + p.width <= 320 && s.y > p.y && s.y + s.height < t.y);
  assert.ok(c.x > s.x + s.width - 1 && c.x + c.width <= p.x + p.width);
  await click(remove);
  await jump.waitFor({state: 'detached'});
  await shot('catalog-narrow-cancel');
  assert.equal((await box(draft)).x, t.x);
  assert.equal((await box(draft)).width, t.width);
  console.log('PASS reply menu, standalone switches, edit states, code, reset, themes and width.');
}

// Hold one reversed selection while removing and reattaching a reply.
// The inline quote must survive sending, editing and a second round trip.
async function testCombined() {
  const sticky = panel.locator('#chat-reply');
  const card = panel.locator('#quote-card');
  const cancel = panel.locator('#reply-remove');
  const now = () => page.evaluate(() => String(getSelection()));
  const topText = 'Проверка релиза';
  const bottomText = 'Осталось проверить **Android**.';
  const source = topText + '\n\uFFFC\n' + bottomText;
  const agent = id('message-text-result');
  await replyToAgent();
  await sticky.waitFor();
  await pause(440);
  const textBounds = await box(agent);
  // Drag over the first sentence in the real transcript, then quote it
  // into a draft with a pinned source. Verify the exact text on copy.
  await page.mouse.move(textBounds.x + 2, textBounds.y + 12);
  await page.mouse.down();
  await page.mouse.move(textBounds.x + 284, textBounds.y + 12, {steps: 12});
  await page.mouse.up();
  await pause();
  await page.mouse.click(textBounds.x + 37, textBounds.y + 12, {button: 'right'});
  await option('Цитировать').waitFor();
  await pause();
  await click(option('Цитировать'));
  await card.waitFor();
  await pause(540);
  await page.keyboard.insertText(bottomText);
  await pause(520);
  await press('Control+Home');
  await page.keyboard.insertText(topText);
  await pause(630);
  await page.mouse.move(5, 5);
  await shot('dual-setup');
  assert.equal(await readText(), source);
  assert.equal(await sticky.count(), 1);
  assert.equal(await card.count(), 1);
  const input = await box(field);
  const ref = await box(card);
  // Calibrate to real caret stops. Composer insets and glyph advances may
  // differ across targets, but the selected UTF-16 offsets must be identical.
  async function stopAt(offset, y, guess) {
    let dx = guess;
    for (let attempt = 0; attempt < 8; attempt++) {
      await page.mouse.click(input.x + dx, y);
      await pause(95);
      const at = await page.evaluate(() => getSelection().anchorOffset);
      if (at === offset) return [input.x + dx, y];
      dx += Math.sign(offset - at) * 4;
      assert.ok(dx > 0 && dx < input.width);
    }
    throw new Error('No visible caret stop for ' + offset);
  }
  const a = await stopAt(10, ref.y - 12, 94);
  const b = await stopAt(22, ref.y + ref.height + 12, 38);
  await press('Control+Home');
  await pause(590);
  await page.mouse.move(...b);
  await page.mouse.down();
  await page.mouse.move(...a, {steps: 11});
  await page.mouse.up();
  await pause();
  await page.mouse.move(8, 6);
  await shot('dual-selected');
  assert.equal(await now(), source.slice(10, 22));
  await click(cancel);
  await sticky.waitFor({state: 'detached'});
  await card.waitFor();
  await pause();
  await shot('dual-unpin');
  assert.equal(await now(), source.slice(10, 22));
  await press('Shift+ArrowRight');
  assert.equal(await now(), source.slice(11, 22));
  await press('Shift+ArrowLeft');
  assert.equal(await now(), source.slice(10, 22));
  await replyToAgent();
  await sticky.waitFor();
  await pause(650);
  assert.equal(await now(), source.slice(10, 22));
  await page.mouse.move(8, 6);
  await shot('dual-repinned');

  const validSelection = source.slice(10, 22);
  const count = await page.evaluate(() => window.copies.length);
  await press('Control+c');
  await page.waitForFunction((n) => window.copies.length > n, count);
  const copied = await page.evaluate(() => window.copies.at(-1)['text/plain']);
  assert.ok(!copied.includes('\uFFFC') && !copied.includes('В ответ'));
  assert.equal(copied.split('> ').length, 2);
  assert.equal(copied, 'елиза\n> Готовы **два из трёх** этапов релиза.\nОста');
  assert.equal(await now(), validSelection);
  await page.keyboard.insertText('X');
  await pause(500);
  await card.waitFor({state: 'detached'});
  assert.equal(await readText(), 'Проверка рXлось проверить **Android**.');
  assert.equal(await sticky.count(), 1);
  await shot('dual-replace');
  await press('Control+z');
  await card.waitFor();
  await pause();
  assert.equal(await readText(), source);
  assert.equal(await now(), validSelection);
  await press('Shift+ArrowRight');
  assert.equal(await now(), source.slice(11, 22));
  await press('Shift+ArrowLeft');
  assert.equal(await now(), validSelection);
  await shot('dual-undo');
  await click(id('chat-send'));
  await sticky.waitFor({state: 'detached'});
  await card.waitFor({state: 'detached'});
  const posted = page.locator('[id^="message-user-"]').first();
  await posted.waitFor();
  await id('chat-send').waitFor({timeout: 16000});
  await page.mouse.move(4, 5);
  await pause(820);
  await shot('dual-sent');
  const user = (await posted.getAttribute('id')).slice('message-'.length);
  await editMessage(user);
  await sticky.waitFor();
  await card.waitFor();
  await pause();
  await panel.locator('#chat-edit-source').waitFor();
  assert.equal(await readText(), source);
  assert.match(await panel.locator('#reply-follow').textContent(), /^В ответ Агент/u);
  assert.equal(await panel.locator('#quote-card').count(), 1);
  await page.mouse.move(6, 6);
  await pause(650);
  await shot('dual-edit');
  // Compose draws on the canvas. Send the secondary press at the live
  // card coordinates instead of clicking its accessibility proxy.
  const quoteBounds = await box(card);
  await page.mouse.click(quoteBounds.x + quoteBounds.width / 2, quoteBounds.y + quoteBounds.height / 2, {
    button: 'right',
  });
  await id('quote-remove').waitFor();
  await pause();
  await click(id('quote-remove'));
  await card.waitFor({state: 'detached'});
  await sticky.waitFor();
  await panel.locator('#chat-edit-source').waitFor();
  assert.equal(await readText(), topText + '\n' + bottomText);
  await shot('dual-remove-quote');
  await press('Control+z');
  await card.waitFor();
  assert.equal(await readText(), source);
  await page.setViewportSize({width: 320, height: 1000});
  await pause(830);
  await shot('dual-resize');
  assert.equal(await readText(), source);
  await press('Escape');
  await pause(510);
  assert.match(await panel.locator('#reply-follow').textContent(), /^Редактирование сообщения/u);
  assert.equal(await readText(), source);
  await press('Escape');
  await pause(550);
  await sticky.waitFor({state: 'detached'});
  assert.equal(await card.count(), 1);
  assert.equal(await readText(), source);
  await shot('dual-plain');
  console.log(
    'PASS',
    target,
    'reply plus quote, reverse mouse anchor, copy, undo, send, edit, independent controls and resize.'
  );
}

async function testConversation() {
  const pin = panel.locator('#chat-reply');
  const jump = panel.locator('#reply-follow');
  // The accessible source is one button containing both text rows.
  const author = async () => (await jump.textContent()).split('\n')[0];
  const content = async () => (await jump.textContent()).split('\n').slice(1).join('\n');
  const cancel = panel.locator('#reply-remove');
  const original = panel.locator('#chat-edit-source');
  const cancelEdit = panel.locator('#chat-cancel-edit');
  const neutral = async () => {
    await page.mouse.move(2, 3);
    await pause(640);
  };
  const measure = async () => {
    const [header, border, input, close] = await Promise.all(
      [pin, panel, panel.locator('#chat-editor-viewport'), cancel].map(box)
    );
    const offset = header.y - border.y;
    assert.ok(Math.abs(offset - 5) <= 1, 'The source must be inside the top edge');
    assert.ok(close.x >= header.x && close.x + close.width <= header.x + header.width + 1);
    assert.ok(input.y >= header.y + header.height - 1, 'The field overlaps its pinned source');
    return [header.x - border.x, offset, header.width, header.height, close.x - header.x, close.width];
  };
  await shot('empty');
  await replyToAgent();
  await neutral();
  await pin.waitFor();
  await shot('web-open');
  assert.equal(await author(), 'В ответ Агент');
  assert.match(await content(), /Готовы два из трёх этапов/);
  assert.ok(!(await content()).includes('**'));
  assert.equal(await readText(), '');
  const anchorBox = await measure();
  await move(jump);
  await shot('web-share');
  assert.deepEqual(await measure(), anchorBox);
  await move(cancel);
  await shot('web-close');
  assert.deepEqual(await measure(), anchorBox);
  await neutral();
  await shot('web-leave');
  const answer = 'Проверю ещё раз';
  await page.keyboard.insertText(answer);
  await pause();

  // Cross the gallery's 768 dp breakpoint in both directions with a
  // reversed selection. A fresh click here would hide a stolen focus.
  const selection = () => page.evaluate(() => String(getSelection()));
  await press('Control+End');
  await press('Shift+ArrowLeft');
  await press('Shift+ArrowLeft');
  for (const width of [770, 760, 320, 1326]) {
    await page.setViewportSize({width, height: 960});
    await pause(720);
    assert.equal(await selection(), 'аз', 'Selection lost at ' + width);
    await press('Shift+ArrowLeft');
    assert.equal(await selection(), 'раз');
    await press('Shift+ArrowRight');
    assert.equal(await selection(), 'аз');
    assert.equal(await readText(), answer);
    await shot('selection-' + width);
  }
  await press('Control+a');
  assert.equal(await page.evaluate(() => String(getSelection())), answer);
  await click(cancel);
  await pin.waitFor({state: 'detached'});
  await shot('cancelled');
  assert.equal(await readText(), answer);
  assert.equal(await page.evaluate(() => String(getSelection())), answer);
  await replyToAgent();
  await neutral();
  assert.equal(await readText(), answer);
  assert.equal(await page.evaluate(() => String(getSelection())), answer);
  await page.keyboard.insertText('Проверка ввода');
  await pause(340);
  assert.equal(await field.textContent(), 'Проверка ввода');
  await press('Control+z');
  assert.equal(await readText(), answer);
  await click(id('chat-send'));
  await pin.waitFor({state: 'detached'});
  const posted = page.locator('[id^="message-user-"]').first();
  await posted.waitFor();
  await id('chat-send').waitFor({timeout: 16000});
  await neutral();
  await shot('sent');
  const user = (await posted.getAttribute('id')).slice('message-'.length);
  await editMessage(user);
  await neutral();
  await original.waitFor();
  await shot('edit-reply');
  assert.equal(await author(), 'В ответ Агент');
  assert.equal(await readText(), answer);
  assert.deepEqual(await measure(), anchorBox);
  await click(cancelEdit);
  await original.waitFor({state: 'detached'});
  await shot('edit-removed');
  assert.equal(await author(), 'В ответ Агент');
  assert.equal(await readText(), answer);
  await editMessage(user);
  await original.waitFor();
  await click(cancel);
  await original.waitFor({state: 'detached'});
  await shot('reply-removed');
  assert.equal(await author(), 'Редактирование сообщения');
  assert.equal(await content(), answer);
  assert.equal(await readText(), answer);
  await press('Control+a');
  await page.keyboard.insertText('Новая версия');
  await pause();
  assert.equal(await content(), answer);
  await press('Escape');
  await pin.waitFor({state: 'detached'});
  assert.equal(await readText(), 'Новая версия');
  await editMessage('question');
  await neutral();
  assert.equal(await author(), 'Редактирование сообщения');
  assert.match(await content(), /Проверь план релиза/);
  await shot('edit-original');
  await press('Escape');
  await pin.waitFor({state: 'detached'});
  await replyToAgent();
  await neutral();
  await press('Control+a');
  const longAnswer = Array.from({length: 26}, (_, n) => 'Строка ' + (n + 1)).join('\n');
  await page.keyboard.insertText(longAnswer);
  await pause(700);
  for (const w of [1326, 320]) {
    await page.setViewportSize({width: w, height: 960});
    await pause(790);
    assert.equal(await field.textContent(), longAnswer);
    const top = await box(pin);
    assert.equal(await readText(), longAnswer);
    const headerPosition = await measure();
    await press('Control+Home');
    await pause(460);
    await shot(w + '-start');
    assert.deepEqual(await box(pin), top);
    await press('Control+End');
    await pause(460);
    await shot(w + '-end');
    assert.deepEqual(await box(pin), top);
    const p = await box(panel);
    await page.mouse.move(p.x + p.width / 2, p.y + p.height * 0.72);
    await page.mouse.wheel(0, -520);
    await pause(420);
    await shot(w + '-scroll');
    assert.deepEqual(await box(pin), top);
    assert.deepEqual(await measure(), headerPosition);
    assert.equal(await readText(), longAnswer);
  }
  await click(cancel);
  await pin.waitFor({state: 'detached'});
  assert.equal(await readText(), longAnswer);
  await shot('small-dismiss');
  console.log('PASS reply, edit, simultaneous sources, selection, both scroll limits and 320 px');
}

try {
  if (combined) await interceptDraftClipboard(page);
  await page.goto(origin + prefix, {waitUntil: 'networkidle', timeout: 60000});
  await id('catalog-search').waitFor({timeout: 35000});
  await page.evaluate(() => document.fonts.ready);
  await pause();
  await click(page.getByRole('radio', {name: 'Светлая тема', exact: true}).first());
  if (standalone) await testCatalog();
  else {
    await openCatalogChat(page);
    await click(page.getByRole('button', {name: 'Развернуть экран', exact: true}).first());
    await field.waitFor();
    await pause();
    if (combined) await testCombined();
    else await testConversation();
  }
  assert.deepEqual(errors, []);
} catch (error) {
  await page.screenshot({path: path.join(folder, 'failure.png')});
  await fs.writeFile(path.join(folder, 'failure.txt'), await page.locator('body').ariaSnapshot());
  throw error;
} finally {
  await fs.writeFile(path.join(folder, 'trace.json'), JSON.stringify(trace, null, 2));
  await browser.close();
  await new Promise((done) => server.close(done));
}
