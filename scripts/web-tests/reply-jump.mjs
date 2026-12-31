// Usage: node scripts/web-tests/reply-jump.mjs run js wasmJs
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium} from 'playwright';
import {clickCenter, openCatalogChat, paint, serveDistribution} from './distribution.mjs';

const [run = 'local', ...targets] = process.argv.slice(2);
assert.match(run, /^[\w-]+$/);
const root = path.resolve('desktopApp/build/visual-gate/ai-chat/sent-reply');
const prefix = '/aurora_compose/';
const browser = await chromium.launch({headless: true});
async function check(target, width) {
  assert.ok(['js', 'wasmJs'].includes(target));
  const folder = path.join(root, run + '-' + target + '-' + width);
  await fs.mkdir(folder, {recursive: true});
  const {origin, server} = await serveDistribution(
    path.resolve('webApp/build/dist', target, 'productionExecutable'),
    prefix
  );
  const page = await browser.newPage({
    viewport: {width: 1280, height: 900},
    deviceScaleFactor: 1,
    colorScheme: 'light',
    locale: 'ru-RU',
  });
  page.setDefaultTimeout(9500);
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  const id = (x) => page.locator('#' + x).first();
  const wait = async (ms = 430) => {
    await page.waitForTimeout(ms);
    await paint(page);
  };
  const png = async (name) => page.screenshot({path: path.join(folder, name + '.png')});
  const bounds = async (n) => {
    await n.waitFor();
    const b = await n.boundingBox();
    assert.ok(b?.width && b?.height);
    return b;
  };
  const click = async (n) => {
    await n.waitFor();
    await clickCenter(page, n);
    await wait();
  };
  const move = async (n) => {
    const b = await bounds(n);
    await page.mouse.move(b.x + b.width / 2, b.y + b.height / 2, {steps: 12});
    await wait(380);
  };
  const source = id('message-result');
  const reply = id('message-sent').locator('#message-reply');
  const scroll = id('chat-feed');
  const trace = [];
  try {
    await page.goto(origin + prefix, {timeout: 60000, waitUntil: 'networkidle'});
    await id('catalog-search').waitFor({timeout: 35000});
    await page.evaluate(() => document.fonts.ready);
    await wait();
    await click(page.getByRole('radio', {name: 'Светлая тема', exact: true}).first());
    await click(id('palette-menu'));
    await click(id('palette-Classic'));
    await openCatalogChat(page);
    await click(page.getByRole('button', {name: 'Развернуть экран', exact: true}).first());
    await click(id('preview-state'));
    await page.keyboard.press('End');
    await wait(400);
    await png('chooser');
    await page.keyboard.press('Enter');
    await reply.waitFor();
    await wait(850);
    if (width === 320) await page.setViewportSize({width, height: 815});
    await wait(780);
    await page.mouse.move(4, 3);
    await wait(850);
    assert.equal(await page.evaluate(() => visualViewport.scale * devicePixelRatio), 1);
    const initial = await bounds(reply);
    await png('web-open');
    await move(reply);
    await png('web-share');
    assert.deepEqual(await bounds(reply), initial);
    assert.equal(await reply.getAttribute('role'), 'button');
    assert.equal(await reply.locator('#reply-remove').count(), 0);
    const visibleBefore = await source.count();
    await fs.writeFile(path.join(folder, 'before.txt'), await page.locator('body').ariaSnapshot());

    assert.ok(initial.width > 130 && initial.height > 8);
    assert.equal(visibleBefore, 0, 'This fixture must cross unmounted rows');
    assert.equal(await reply.locator('#quote-toggle').count(), 0);
    assert.equal(await reply.textContent(), 'Готовы 2 из 3 этапов.');
    const mode = await page.evaluate(() => ({
      scale: visualViewport.scale,
      ratio: devicePixelRatio,
      fonts: performance
        .getEntriesByType('resource')
        .map((r) => r.name.split('/').pop())
        .filter((f) => /\.(ttf|woff)/.test(f)),
    }));
    const labels = await reply.evaluate((node) => {
      const all = [node, ...node.querySelectorAll('*')];
      return all.map((element) => {
        const style = getComputedStyle(element);
        return {
          id: element.id,
          role: element.getAttribute('role'),
          name: element.getAttribute('aria-label'),
          rect: element.getBoundingClientRect().toJSON(),
          font: style.font,
          background: style.backgroundColor,
          color: style.color,
        };
      });
    });
    await fs.writeFile(path.join(folder, 'geometry.json'), JSON.stringify({mode, labels}, null, 2));
    const recorder = await page.context().newCDPSession(page);
    const frames = [];
    recorder.on('Page.screencastFrame', (event) => {
      recorder.send('Page.screencastFrameAck', {sessionId: event.sessionId}).catch(() => {});
      frames.push({stamp: event.metadata.timestamp, bytes: Buffer.from(event.data, 'base64')});
    });
    await recorder.send('Page.startScreencast', {
      format: 'jpeg',
      quality: 87,
      everyNthFrame: 1,
      maxWidth: 1280,
      maxHeight: 900,
    });
    await page.mouse.down();
    await page.waitForTimeout(125);
    const started = Date.now() / 1000;
    await page.mouse.up();
    await page.mouse.move(3, 4);
    await source.waitFor();
    await wait(280);
    const final = await bounds(source);
    const f = await bounds(scroll);
    const composer = await bounds(id('chat-composer'));
    assert.ok(final.y >= f.y - 1 && final.y + final.height <= composer.y + 1);
    const patch = {
      x: Math.floor(final.x + 4),
      y: Math.floor(final.y + 4),
      width: Math.floor(final.width - 8),
      height: Math.floor(final.height - 8),
    };
    const sourceShot = (name) => page.screenshot({clip: patch, path: path.join(folder, name + '.png')});
    const bright = await sourceShot('source-active');
    await png('lit');
    await fs.writeFile(path.join(folder, 'lit.txt'), await page.locator('body').ariaSnapshot());
    assert.deepEqual(await bounds(source), final);
    await page.waitForTimeout(1650);
    await recorder.send('Page.stopScreencast');
    await recorder.detach();
    const rest = await sourceShot('source-rest');
    assert.ok(!bright.equals(rest), 'The source must be highlighted before the cue fades');
    await png('rest');
    assert.deepEqual(await bounds(source), final);
    for (const [i, frame] of frames.entries()) {
      trace.push({i, ms: Math.round((frame.stamp - started) * 1000)});
      await fs.writeFile(path.join(folder, 'frame-' + String(i).padStart(3, '0') + '.jpg'), frame.bytes);
    }
    assert.ok(trace.length >= 5);
    await click(id('chat-tail'));
    await reply.waitFor();
    await wait(1150);
    assert.deepEqual(await bounds(reply), initial);
    await png('returned');
    // Dark theme and a hit on the quote glyph. The header cannot intercept it.
    await click(page.getByRole('radio', {name: 'Тёмная тема', exact: true}).first());
    await wait(450);
    const glyph = await bounds(reply);
    await png('dark-open');
    await page.mouse.click(glyph.x + glyph.width - 11, glyph.y + 10);
    await page.mouse.move(3, 4);
    await source.waitFor();
    await wait(280);
    const dark = await bounds(source);
    // Web uses a different text grade in dark mode. Compare each bubble
    // against its own resting layout and the actual reading viewport.
    assert.equal(dark.y, final.y);
    assert.ok(dark.y >= f.y && dark.y + dark.height <= composer.y);
    await png('dark-lit');
    const darkActive = await sourceShot('dark-source-active');
    await wait(1740);
    await png('dark-rest');
    assert.deepEqual(await bounds(source), dark);
    assert.ok(!darkActive.equals(await sourceShot('dark-source-rest')));
    await fs.writeFile(
      path.join(folder, 'travel.json'),
      JSON.stringify({width, initial, final, dark, f, composer, patch}, null, 2)
    );
    assert.deepEqual(errors, []);

    console.log('PASS', target, width, trace.length);
  } catch (error) {
    await png('failure');
    await fs.writeFile(path.join(folder, 'failure.txt'), await page.locator('body').ariaSnapshot());
    console.error(error);
    process.exitCode = 1;
  } finally {
    await fs.writeFile(path.join(folder, 'trace.json'), JSON.stringify({trace, errors}, null, 2));
    await page.close();
    await new Promise((done) => server.close(done));
  }
}
try {
  for (const target of targets.length ? targets : ['js', 'wasmJs'])
    for (const w of [1280, 320]) await check(target, w);
} finally {
  await browser.close();
}
