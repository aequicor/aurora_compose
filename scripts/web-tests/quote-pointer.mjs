import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium} from 'playwright';
import {clickCenter, paint, serveDistribution} from './distribution.mjs';
import {interceptDraftClipboard} from './draft-clipboard.mjs';

const [pass = 'local', ...filters] = process.argv.slice(2);
const pairOnly = filters.includes('--pair-only');
const targets = filters.filter((name) => name !== '--pair-only');
assert.match(pass, /^[\w-]+$/);
const root = path.resolve('desktopApp/build/visual-gate/ai-chat/mouse');
const browser = await chromium.launch({headless: true});
const single = 'Проверка релиза\n\uFFFC\nОсталось проверить **Android**.';
const pair = 'Проверка релиза\r\n\uFFFC\r\n\uFFFC\r\nОсталось проверить';

async function exercise(target, width, paired) {
  const source = paired ? pair : single;
  const labels = paired ? ['> Тесты', '> Сборка'] : ['> Тесты пройдены'];
  const folder = path.join(root, pass + '-' + target + '-' + width + (paired ? '-pair' : ''));
  await fs.mkdir(folder, {recursive: true});
  const prefix = '/aurora_compose/';
  const dist = path.resolve('webApp/build/dist', target, 'productionExecutable');
  const {origin, server} = await serveDistribution(dist, prefix);
  const page = await browser.newPage({
    viewport: {width: 1280, height: 980},
    deviceScaleFactor: 1,
    locale: 'ru-RU',
    colorScheme: 'light',
  });
  const issues = [];
  const trace = [];
  const shots = new Map();
  page.on('pageerror', (error) => issues.push(error.message));
  page.setDefaultTimeout(9500);
  const settle = async (delay = 90) => {
    await page.waitForTimeout(delay);
    await paint(page);
  };
  const id = (tag) => page.locator('#' + tag).first();
  const field = id('live-preview').locator('#chat-input').first();
  const cards = id('live-preview').locator('#quote-card');
  const card = cards.first();
  const bounds = async (node) => {
    await node.waitFor();
    const box = await node.boundingBox();
    assert.ok(box && box.width > 0 && box.height > 0, 'Missing editor geometry');
    return box;
  };
  const press = async (key) => {
    await page.keyboard.press(key);
    await settle();
  };
  const screen = (name) => page.screenshot({path: path.join(folder, name + '.png')});
  const raw = () => page.locator('.compose-backing-field:focus').evaluate((n) => n.value ?? n.textContent);
  const selection = () => page.evaluate(() => String(getSelection()));
  await interceptDraftClipboard(page);
  try {
    await page.goto(origin + prefix, {waitUntil: 'networkidle', timeout: 65000});
    const search = id('catalog-search');
    await search.waitFor({timeout: 30000});
    await settle(380);
    await clickCenter(page, search);
    await page.locator('.compose-backing-field:focus').waitFor({state: 'attached'});
    await page.keyboard.insertText('ChatReference');
    await settle(350);
    const row = id('section-Components').getByRole('button', {name: 'Цитата в чате', exact: true});
    await row.waitFor();
    await clickCenter(page, row);
    await card.waitFor();
    await page.evaluate(() => document.fonts.ready);
    await settle(450);
    await clickCenter(page, page.getByRole('radio', {name: 'Светлая тема', exact: true}).first());
    if (paired) {
      await settle(430);
      await clickCenter(page, page.getByRole('button', {name: /^Состояние, /u}).first());
      await settle(420);
      await clickCenter(page, page.getByText('Две цитаты', {exact: true}).last());
      await cards.nth(1).waitFor();
    }
    if (width === 320) await page.setViewportSize({width, height: 1060});
    await settle(880);
    assert.equal(await page.evaluate(() => devicePixelRatio * visualViewport.scale), 1);

    const box = await bounds(field);
    const ref = await bounds(card);
    const x = box.x;
    const top = ref.y - 12;
    const lastRef = paired ? await bounds(cards.nth(1)) : ref;
    const bottom = lastRef.y + lastRef.height + 12;
    const middle = ref.y + ref.height / 2;
    // These are measured caret stops on the Russian example, relative to
    // the mounted input. Check the actual source offset before using each.
    const points = {
      a: [x + 94, top],
      b: [x + 39, bottom],
      first: [x + 29, top],
      last: [x + 116, bottom],
      bold: [x + (width === 320 ? 30 : 201), bottom + (width === 320 ? 24 : 0)],
      l: [ref.x + 18, middle],
      r: [ref.x + ref.width - 53, middle],
      trailingIcon: [ref.x + ref.width - 12, middle],
    };
    const move = (point, steps = 1) => page.mouse.move(...points[point], {steps});
    const click = async (point) => {
      await move(point);
      await page.mouse.down();
      await page.mouse.up();
      await settle();
    };
    async function reset() {
      // After a reverse drag the floating format affordance may cover
      // the left edge of the quote. Collapse via the still focused editor.
      if (!await page.locator('.compose-backing-field:focus').count()) await click('a');
      await press('ArrowLeft');
      await press('Control+Home');
      assert.equal(await raw(), source);
    }
    const offsets = paired ? {a: 10, b: 27} : {a: 10, b: 22, first: 3, last: 31, bold: 42};
    for (const [point, offset] of Object.entries(offsets)) {
      await reset();
      await click(point);
      const at = await page.evaluate(() => getSelection().anchorOffset);
      if (at !== offset) issues.push(point + ' anchor ' + at + ' expected ' + offset);
    }

    async function begin(point, word = false) {
      if (word) {
        await move(point);
        await page.mouse.down();
        await page.mouse.up();
        await settle(42);
      } else await move(point);
      await page.mouse.down({clickCount: word ? 2 : 1});
      await settle(65);
    }
    async function observe(name, anchor, end, {same, held = false, copy = !held && end !== anchor} = {}) {
      if (!held) await page.mouse.move(2, 2);
      await settle(held ? 80 : 230);
      const current = await selection();
      const expected = source.slice(Math.min(anchor, end), Math.max(anchor, end));
      const actualCard = await bounds(card);
      const image = await page.screenshot({clip: box, path: path.join(folder, name + '.png')});
      const matches = same ? image.equals(shots.get(same)) : true;
      shots.set(name, image);
      const item = {name, anchor, end, current, expected, same, matches, actualCard};
      trace.push(item);
      if (!matches) issues.push(name + ' pixels differ from ' + same);
      if (current !== expected)
        issues.push(name + ' selected ' + JSON.stringify(current) + ' expected ' + JSON.stringify(expected));
      if (!expected.length) {
        const pos = await page.evaluate(() => getSelection().anchorOffset);
        if (pos !== end) issues.push(name + ' caret ' + pos + ' expected ' + end);
      }
      if (JSON.stringify(actualCard) !== JSON.stringify(ref)) issues.push(name + ' moved reference');
      if (copy && current.length) {
        const count = await page.evaluate(() => window.copies.length);
        await press('Control+c');
        await page.waitForFunction((n) => window.copies.length > n, count);
        const payload = await page.evaluate(() => window.copies.at(-1));
        item.copied = payload['text/plain'];
        let quoteIndex = 0;
        item.expectedCopy =
          expected.replaceAll('\uFFFC', () => labels[quoteIndex++]) +
          (Math.max(anchor, end) === 42 ? '**' : '');
        if (item.copied !== item.expectedCopy)
          issues.push(name + ' clipboard ' + JSON.stringify(item.copied));
        if (JSON.stringify(payload).includes('\uFFFC')) issues.push(name + ' leaked a reference placeholder');
        if ((await selection()) !== current) issues.push(name + ' collapsed during copy');
      }
      if (['P01', 'P02', 'P09', 'P10', 'P15', 'P16', 'P25'].includes(name)) await screen('full-' + name);
    }
    async function finish(name, anchor, end, options = {}) {
      await page.mouse.up({clickCount: options.word ? 2 : 1});
      await observe(name, anchor, end, options);
    }
    async function drag(name, start, target, a, b, options = {}) {
      await reset();
      await begin(start, options.word);
      await move(target, options.steps ?? 1);
      await finish(name, a, b, options);
    }
    async function shiftClick(name, start, target, a, b, same) {
      await reset();
      await click(start);
      await page.keyboard.down('Shift');
      await click(target);
      await page.keyboard.up('Shift');
      await observe(name, a, b, {same});
    }
    async function replaceAndUndo(name, value, start, end) {
      await page.keyboard.insertText('X');
      await settle(300);
      const result = await raw();
      trace.at(-1).replacement = result;
      if (result !== value) issues.push(name + ' replaced ' + JSON.stringify(result));
      await screen(name + '-replaced');
      await press('Control+z');
      await card.waitFor();
      await settle(270);
      assert.equal(await raw(), source);
      await observe(name + '-undo', start, end, {same: name, copy: false});
    }

    if (paired) {
      await screen('pair');
      await drag('P33', 'a', 'b', 10, 27, {steps: 14});
      await drag('P34', 'b', 'a', 27, 10, {steps: 14, same: 'P33'});
      await drag('P35', 'a', 'b', 9, 31, {steps: 12, word: true});
      await drag('P36', 'b', 'a', 31, 9, {steps: 12, word: true, same: 'P35'});
      await shiftClick('P37', 'a', 'b', 10, 27, 'P33');
      await shiftClick('P38', 'b', 'a', 27, 10, 'P33');
      assert.equal(await raw(), source);
      await screen('full-P38');
      await press('Control+Home');

      // Following either quote must open its own source. Also exercise the
      // second link after removing the first object from the actual editor.
      async function follow(index, expected) {
        const area = await bounds(cards.nth(index));
        await page.mouse.click(area.x + 24, area.y + area.height / 2);
        const original = id('live-preview').locator('#message-' + expected);
        await original.waitFor();
        const back = page.getByRole('button', {name: 'Назад', exact: true}).first();
        await settle(450);
        await screen('open-' + expected + '-' + index);
        await clickCenter(page, back);
        await card.waitFor();
        await settle(490);
      }
      await follow(0, 'suite');
      await follow(1, 'build');
      const first = await bounds(cards.first());
      await page.mouse.click(first.x + 24, first.y + first.height / 2, {button: 'right'});
      const dialog = id('chat-dialog');
      const remove = dialog.locator('#quote-remove');
      await remove.waitFor();
      await settle(420);
      await clickCenter(page, remove);
      await dialog.waitFor({state: 'detached'});
      await settle(470);
      assert.equal(await cards.count(), 1);
      await follow(0, 'build');
      assert.deepEqual(issues, []);
      console.log('PASS', target, width, 'P33–P38, two quotes, CRLF, independent sources and removal');
      return;
    }

    await reset();
    await begin('a');
    await move('l', 5);
    await observe('P01-left', 10, 16, {held: true});
    await move('r', 5);
    await observe('P01-right', 10, 17, {held: true});
    await move('b', 6);
    await finish('P01', 10, 22);
    await reset();
    await begin('b');
    await move('r', 5);
    await observe('P02-right', 22, 17, {held: true});
    await move('l', 5);
    await observe('P02-left', 22, 16, {held: true});
    await move('a', 6);
    await finish('P02', 22, 10, {same: 'P01'});
    for (const [name, start, across, stop, anchor, end] of [
      ['P03', 'a', 'b', 'first', 10, 3],
      ['P04', 'b', 'a', 'last', 22, 31],
    ]) {
      await reset();
      await begin(start);
      await move(across, 4);
      await move(start, 4);
      await observe(name + '-back', anchor, anchor, {held: true});
      await move(stop, 3);
      await finish(name, anchor, end);
    }
    await drag('P05', 'l', 'b', 16, 22);
    await drag('P06', 'r', 'a', 17, 10);
    await drag('P07', 'l', 'a', 16, 10);
    await drag('P08', 'r', 'b', 17, 22);

    // Keep the second press held throughout. A double-click followed by a
    // third mouse-down is a different gesture which selects a paragraph.
    for (const [name, start, end, side1, side2, anchor, stop, cardEnd, wordStart, wordEnd] of [
      ['P09', 'a', 'b', 'l', 'r', 9, 26, 17, 9, 15],
      ['P10', 'b', 'a', 'r', 'l', 26, 9, 16, 18, 26],
    ]) {
      await reset();
      await begin(start, true);
      await observe(name + '-start', wordStart, wordEnd, {held: true});
      await move(side1, 4);
      await observe(name + '-card', anchor, cardEnd, {held: true});
      await move(side2, 4);
      await observe(name + '-cross', anchor, cardEnd, {held: true, same: name + '-card'});
      await move(end, 4);
      await finish(name, anchor, stop, {word: true, same: name === 'P10' ? 'P09' : undefined});
    }
    await reset();
    await begin('a', true);
    await move('last', 5);
    await observe('P11-wide', 9, 36, {held: true});
    await move('b', 5);
    await observe('P11-shrink', 9, 26, {held: true, same: 'P09'});
    await move('a', 5);
    await observe('P11-back', 9, 15, {held: true, same: 'P09-start'});
    await move('first', 4);
    await finish('P11', 15, 0, {word: true});
    await reset();
    await begin('b', true);
    await move('first', 5);
    await observe('P12-wide', 26, 0, {held: true});
    await move('a', 5);
    await observe('P12-shrink', 26, 9, {held: true, same: 'P09'});
    await move('b', 5);
    await observe('P12-back', 18, 26, {held: true, same: 'P10-start'});
    await move('last', 4);
    await finish('P12', 18, 36, {word: true});

    await drag('P13', 'a', 'bold', 9, 48, {word: true, steps: 6});
    await replaceAndUndo('P13', 'Проверка X.', 9, 48);
    await drag('P14', 'bold', 'a', 48, 9, {word: true, steps: 6, same: 'P13'});
    await replaceAndUndo('P14', 'Проверка X.', 48, 9);

    await shiftClick('P15', 'a', 'b', 10, 22, 'P01');
    await shiftClick('P16', 'b', 'a', 22, 10, 'P01');
    async function extend(point, name, a, b, same) {
      await page.keyboard.down('Shift');
      await click(point);
      await page.keyboard.up('Shift');
      await observe(name, a, b, {same});
    }
    await extend('l', 'P17-left', 22, 16, 'P05');
    await extend('r', 'P17-right', 22, 17, 'P08');
    await extend('last', 'P17', 22, 31, 'P04');
    await reset();
    await click('a');
    await extend('r', 'P18-right', 10, 17, 'P06');
    await extend('l', 'P18-left', 10, 16, 'P07');
    await extend('first', 'P18', 10, 3, 'P03');
    await shiftClick('P19', 'a', 'trailingIcon', 10, 17, 'P06');
    for (const [name, start, down, stop, a, b] of [
      ['P20', 'a', 'first', 'b', 10, 22],
      ['P21', 'b', 'last', 'a', 22, 10],
    ]) {
      await reset();
      await click(start);
      await page.keyboard.down('Shift');
      await begin(down);
      await move(stop, 8);
      await page.mouse.up();
      await page.keyboard.up('Shift');
      await observe(name, a, b, {same: 'P01'});
    }
    for (const [name, start, stop, a, b, shift] of [
      ['P22', 'a', 'bold', 10, 42, false],
      ['P23', 'bold', 'a', 42, 10, false],
      ['P24', 'a', 'bold', 10, 42, true],
      ['P25', 'bold', 'a', 42, 10, true],
    ]) {
      const same = name === 'P22' ? undefined : 'P22';
      if (shift) await shiftClick(name, start, stop, a, b, same);
      else await drag(name, start, stop, a, b, {same, steps: 7});
      await replaceAndUndo(name, 'Проверка рX**roid**.', a, b);
    }
    await drag('P26', 'a', 'b', 10, 22, {same: 'P01'});
    await drag('P27', 'b', 'a', 22, 10, {same: 'P01'});
    await drag('P28', 'a', 'b', 9, 26, {same: 'P09', word: true});
    await drag('P29', 'b', 'a', 26, 9, {same: 'P09', word: true});
    await extend('l', 'P30', 26, 16);
    await press('Control+x');
    await card.waitFor({state: 'detached'});
    assert.equal(await raw(), 'Проверка релиза\n проверить **Android**.');
    await press('Control+z');
    await card.waitFor();
    await observe('P30-undo', 26, 16, {same: 'P30'});
    await drag('word-forward', 'a', 'b', 9, 26, {same: 'P09', word: true});
    await extend('r', 'P31', 9, 17);
    await reset();
    await begin('a', true);
    await move('b', 2);
    await page.mouse.up({clickCount: 2});
    await click('a');
    await observe('P32', 10, 10);

    // Continue by keyboard: the backing DOM can report the same sorted
    // bounds for opposite drags. The next Shift+arrow checks the active end.
    for (const [name, start, stop, a, b, next, key, back] of [
      ['P39', 'a', 'b', 10, 22, 21, 'ArrowLeft', 'ArrowRight'],
      ['P40', 'b', 'a', 22, 10, 11, 'ArrowRight', 'ArrowLeft'],
    ]) {
      await reset();
      await begin(start);
      await move(stop, 5);
      await page.mouse.up();
      await settle();
      await press('Shift+' + key);
      await observe(name + '-adjust', a, next);
      await press('Shift+' + back);
      await observe(name, a, b, {same: 'P01'});
    }
    assert.equal(await raw(), source);
    assert.deepEqual(issues, []);
    console.log(
      'PASS',
      target,
      width,
      trace.length,
      'mouse states, including forward/backward selection and undo'
    );
  } catch (error) {
    await screen('failure').catch(() => {});
    console.error(target, width, error);
    process.exitCode = 1;
  } finally {
    await fs.writeFile(
      path.join(folder, 'trace.json'),
      JSON.stringify({target, width, issues, trace}, null, 2)
    );
    await page.close();
    await new Promise((resolve) => server.close(resolve));
  }
}

try {
  for (const platform of targets.length ? targets : ['js', 'wasmJs']) {
    assert.ok(['js', 'wasmJs'].includes(platform));
    for (const width of [1280, 320]) {
      if (!pairOnly) await exercise(platform, width, false);
      await exercise(platform, width, true);
    }
  }
} finally {
  await browser.close();
}
