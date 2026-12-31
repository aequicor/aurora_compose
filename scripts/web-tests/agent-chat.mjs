import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { serveDistribution, openCatalogChat, paint } from './distribution.mjs';

const root = path.resolve('build/reports/agent-chat-web');
const prefix = '/aurora_compose/';
const targets = process.argv.length > 2 ? process.argv.slice(2) : ['js', 'wasmJs'];
const results = [];

async function checkChat(browser, target) {
  assert.ok(['js', 'wasmJs'].includes(target));
  const dist = path.resolve('webApp/build/dist', target, 'productionExecutable');
  const out = path.join(root, target);
  await fs.mkdir(out, { recursive: true });
  const { origin, server } = await serveDistribution(dist, prefix);
  const page = await browser.newPage({ viewport: { width: 1280, height: 980 }, deviceScaleFactor: 1 });
  const errors = [];
  const wasm = new Set();
  page.setDefaultTimeout(9000);
  page.on('pageerror', error => errors.push(String(error)));
  page.on('response', response => {
    if (response.status() >= 400) errors.push(response.url());
    if (response.url().endsWith('.wasm') && response.status() === 200) wasm.add(response.url());
  });
  async function shot(name) {
    await paint(page);
    await page.screenshot({ path: path.join(out, name + '.png') });
  }
  async function click(locator) {
    // Compose replaces the semantic node when the popup or palette changes.
    // Wait for a real, stationary target before moving the pointer.
    let previous;
    const until = Date.now() + 9000;
    do {
      await locator.waitFor({ state: 'visible' });
      await paint(page);
      const bounds = await locator.boundingBox();
      if (bounds && ['x','y','width','height'].every(k => bounds[k] === previous?.[k])) {
        await page.mouse.click(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
        await paint(page);
        return;
      }
      previous = bounds;
    } while (Date.now() < until);
    throw new Error('Unstable click target ' + locator);
  }
  async function chooseScenario(index) {
    await click(id('preview-state'));
    const option = id('preview-state-option-' + index);
    await option.waitFor({ state: 'attached' });
    await page.waitForTimeout(280);
    const frame = await option.boundingBox();
    if (frame && frame.y >= 0 && frame.y + frame.height <= page.viewportSize().height) {
      await click(option);
    } else {
      await page.keyboard.press('Home');
      for (let i = 0; i < index; ++i) {
        await page.keyboard.press('ArrowDown');
        await paint(page);
      }
      await page.keyboard.press('Enter');
    }
    await option.waitFor({ state: 'detached' });
    await page.waitForTimeout(300);
  }
  const id = name => page.locator('#' + name);
  try {
    await page.goto(origin + prefix, { waitUntil: 'networkidle', timeout: 60000 });
    await openCatalogChat(page);
    await shot('chat');
    await click(id('chat-input'));
    await page.keyboard.insertText('Check **layout**');
    await id('chat-input').filter({ hasText: 'layout' }).waitFor();
    await page.keyboard.press('Enter');
    await id('chat-stop').waitFor();
    await click(id('chat-stop'));
    await id('chat-send').waitFor();
    await shot('stopped');
    await click(id('chat-input'));
    await page.keyboard.insertText('@rea');
    await id('suggestion-readme').waitFor();
    await page.keyboard.press('Enter');
    await id('chat-suggestions').waitFor({ state: 'detached' });
    await id('chat-input').filter({ hasText: 'README' }).waitFor();
    await page.setViewportSize({ width: 320, height: 940 });
    await page.waitForTimeout(550);
    await id('chat-input').filter({ hasText: 'README' }).waitFor();
    await shot('narrow');
    await page.setViewportSize({ width: 1280, height: 980 });
    await page.waitForTimeout(480);
    await click(id('palette-menu'));
    await page.waitForTimeout(300);
    await click(id('palette-Monochrome'));
    await page.waitForFunction(() => localStorage.getItem('aurora.gallery.palette') === 'monochrome');
    await id('chat-input').filter({ hasText: 'README' }).waitFor();
    await shot('mono');
    await click(id('palette-menu'));
    await page.waitForTimeout(300);
    await click(id('palette-Classic'));
    await page.waitForFunction(() => localStorage.getItem('aurora.gallery.palette') === 'classic');
    await chooseScenario(1);
    const fixture = Buffer.from('Aurora file • Привет!\n');
    await click(id('chat-input'));
    await page.keyboard.insertText('Do not lose');
    const hasClipboard = await page.evaluate(() => !!navigator.clipboard?.read);
    async function openPicker() {
      const picker = page.waitForEvent('filechooser');
      await click(id('chat-attach'));
      if (hasClipboard) {
        await page.waitForTimeout(280);
        await click(page.getByText('Выбрать файл', { exact: true }));
      }
      return picker;
    }
    if (hasClipboard) {
      // A new, isolated context. Deny clipboard access so no system content is read.
      await page.context().grantPermissions([], { origin });
      const permission = await page.evaluate(async () => (await navigator.permissions.query({name: 'clipboard-read'})).state);
      assert.equal(permission, 'denied');
      await click(id('chat-attach'));
      await page.waitForTimeout(280);
      await click(page.getByText('Вставить из буфера', { exact: true }));
      await page.getByText('Не удалось выполнить действие', { exact: true }).waitFor();
      await id('chat-input').filter({ hasText: 'Do not lose' }).waitFor();
      await shot('denied');
    }
    await (await openPicker()).setFiles([]);
    await page.waitForTimeout(480);
    assert.equal(await id('file-name').count(), 0);
    await id('chat-input').filter({ hasText: 'Do not lose' }).waitFor();
    await (await openPicker()).setFiles({ name: 'notes.txt', mimeType: 'text/plain', buffer: fixture });
    await id('file-name').filter({ hasText: 'notes.txt' }).waitFor();
    await shot('attachment');
    await click(id('file-confirm'));
    await page.waitForTimeout(430);
    const draftMenu = page.locator('[id^="draft-menu-"]');
    await draftMenu.waitFor();
    assert.equal(await draftMenu.count(), 1);
    await click(draftMenu);
    await page.waitForTimeout(300);
    const download = page.waitForEvent('download');
    await click(page.getByText('Сохранить файл', { exact: true }));
    const saved = await download;
    assert.equal(saved.suggestedFilename(), 'notes.txt');
    assert.deepEqual(await fs.readFile(await saved.path()), fixture);
    // Dispatch the same DataTransfer that the browser emits on a native drop.
    const chat = await id('agent-chat').boundingBox();
    const events = await page.evaluate(({ x, y, width, height }) => {
      const dt = new DataTransfer();
      dt.items.add(new File(['Second'], 'dropped.txt', { type: 'text/plain' }));
      function send(type, clientX, clientY) {
        const event = new DragEvent(type, { dataTransfer: dt, clientX, clientY, bubbles: true, cancelable: true });
        document.dispatchEvent(event);
        return event.defaultPrevented;
      }
      // Compose prevents dragover globally. Only a drop tells us which component consumed the data.
      return [send('drop', 10, 10), send('dragover', x+width/2, y+height/2), send('drop', x+width/2, y+height/2)];
    }, chat);
    assert.deepEqual(events, [false, true, true]);
    await id('file-name').filter({hasText: 'dropped.txt'}).waitFor();
    await shot('drop');
    await page.keyboard.press('Escape');
    await id('file-name').waitFor({state: 'detached'});
    await id('chat-input').filter({ hasText: 'Do not lose' }).waitFor();
    await page.locator('.compose-backing-field:focus').waitFor({ state: 'attached' });
    await page.getByRole('button', {name: 'notes.txt ' + fixture.length + ' B', exact: true}).waitFor();
    await chooseScenario(5);
    await click(id('answer-option-0'));
    await click(id('question-next'));
    await click(id('question-answer'));
    await page.keyboard.insertText('reports');
    await click(id('question-next'));
    await click(id('question-submit'));
    await id('decision-deny').waitFor();
    await shot('permission');
    await click(id('decision-deny'));
    // The refusal is delivered in Markdown chunks after the tool events finish.
    await page.getByText('Действие отклонено. Файл не записан.', {exact: true}).waitFor({timeout: 30000});
    await id('chat-send').waitFor({timeout: 10000});
    assert.equal(await id('chat-stop').count(), 0);
    await chooseScenario(4);
    await click(page.locator('#chat-composer').getByRole('button', { name: /^Results\.png \d+(?:\.\d+)? (?:B|KiB|MiB)$/ }));
    await click(id('edit-image'));
    await click(id('tool-rotate'));
    await click(id('export-image'));
    await click(id('chat-setting-6'));
    await page.waitForTimeout(850);
    await shot('image-copy');
    await click(id('save-image-copy'));
    await id('file-confirm').waitFor();
    await click(id('file-confirm'));
    await page.locator('#chat-composer').getByRole('button', { name: /^Results - Копия\.png \d+(?:\.\d+)? (?:B|KiB|MiB)$/ }).waitFor();
    assert.ok(wasm.size >= (target === 'wasmJs' ? 2 : 1), 'Missing app or Skiko resources');
    assert.deepEqual(errors, []);
    await fs.rm(path.join(out, 'failure.png'), {force: true});
    await fs.rm(path.join(out, 'semantics.txt'), {force: true});
    results.push({ target, status: 'passed', resources: wasm.size, clipboard: hasClipboard ? 'denied' : 'not available' });
    console.log('PASS', target, 'send, stop, suggestions, resize, palettes, picker cancel, clipboard denial, drop, focus, file round-trip, requests and PNG export');
  } catch (error) {
    await shot('failure').catch(() => {});
    await fs.writeFile(path.join(out, 'semantics.txt'), await page.locator('body').ariaSnapshot().catch(() => ''));
    console.error('FAIL', target, error.message, errors);
    results.push({ target, status: 'failed', message: error.message, errors });
    process.exitCode = 1;
  } finally {
    await page.close();
    await new Promise(resolve => server.close(resolve));
  }
}

const browser = await chromium.launch({ headless: true });
try {
  for (const target of targets) await checkChat(browser, target);
} finally {
  await browser.close();
  await fs.writeFile(path.join(root, 'results.json'), JSON.stringify(results, null, 2) + '\n');
}
