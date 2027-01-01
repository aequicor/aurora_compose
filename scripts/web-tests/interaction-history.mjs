import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, paint, serveDistribution } from './distribution.mjs';

// node scripts/web-tests/interaction-history.mjs [pass-name] [component names...]
const output = path.resolve('desktopApp/build/visual-gate/ai-chat/interactions/history', process.argv[2] || 'web');
const selected = process.argv.slice(3);
const pages = [
  ['ChatCode', 'Код и diff', 'copy-code'],
  ['ToolOutput', 'Вывод инструмента', 'copy-output-preview'],
  ['ToolResult', 'Результат инструмента', 'tool-example'],
  ['ToolCall', 'Вызов инструмента', 'tool-call'],
  ['Thinking', 'Размышления', 'tool-thinking'],
  ['WorkStep', 'Этап работы', 'step-preview'],
  ['WorkHistory', 'Ответ ИИ-агента', 'toggle-work-history'],
];
for (const name of selected) assert.ok(pages.some(row=>row[0]===name), 'Unknown component: '+name);
const prefix = '/aurora_compose/';
const browser = await chromium.launch({headless:true});
const {origin, server} = await serveDistribution(path.resolve('webApp/build/dist/js/productionExecutable'), prefix);
const viewport = {width:1280, height:1200};
const page = await browser.newPage({viewport, deviceScaleFactor:1, colorScheme:'light', locale:'ru-RU'});
page.setDefaultTimeout(6000);
const errors = [];
const measurements = [];
page.on('pageerror', error => errors.push(error.message));
const wait = async (ms=390) => {await page.waitForTimeout(ms); await paint(page);};
const live = page.locator('#live-preview');
const id = key => live.locator('#' + key);
const away = async () => {await page.mouse.move(2, 2); await wait();};
const click = async node => {await node.waitFor(); await clickCenter(page, node); await wait();};
const shot = name => page.screenshot({path:path.join(output,name+'.png')});
const box = async node => {
  await node.waitFor();
  const b = await node.boundingBox();
  const {width,height} = page.viewportSize();
  assert.ok(b && b.width > 0 && b.height > 0 && b.x >= 0 && b.y >= 0 &&
    b.x+b.width <= width && b.y+b.height <= height, String(node)+' '+JSON.stringify(b));
  return b;
};
async function open(name, title, tag) {
  await click(page.locator('#catalog-search'));
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.insertText(name === 'WorkHistory' ? 'AuroraAgentResponse' : 'Aurora'+name);
  await wait(550);
  await click(page.locator('#section-Components').getByRole('button',{name:title,exact:true}));
  await page.locator('#toolbar-title').filter({hasText:title}).waitFor();
  await id(tag).waitFor();
  await wait();
}

async function inspect(name, key) {
  const target = id(key);
  await away();
  const clip = await box(target);
  assert.equal(await target.getAttribute('role'), 'button', key);
  const initial = await page.screenshot({clip});
  await shot(name+'-idle');
  const x = clip.x + clip.width/2, y = clip.y + clip.height/2;
  await page.mouse.move(x, y);
  await wait(300);
  const hover = await page.screenshot({clip});
  assert.deepEqual(await box(target), clip, key+' moved on hover');
  const sample = {name, key, clip, hoverChanged:!initial.equals(hover)};
  measurements.push(sample);
  await shot(name+'-hover');
  if (key === 'tool-verify' && page.viewportSize().width === 320) {
    // The compact title ends in "320 dp". A detached "dp" occupies only
    // about 17 px of the last line. Inspect ink on the canvas, not DOM fonts.
    sample.lastLineInk = await page.evaluate(async png => {
      const image = new Image();
      image.src = 'data:image/png;base64,'+png;
      await image.decode();
      const {width:w,height:h} = image;
      const ctx = new OffscreenCanvas(w,h).getContext('2d');
      ctx.drawImage(image,0,0);
      const pixels = ctx.getImageData(0,h-20,w,20).data;
      let left = w, right = 0;
      for (let i=0;i<w*20;i++) {
        const x=i%w;
        if (x<40 || Math.abs(pixels[i*4]-pixels[0])<40) continue;
        left=Math.min(left,x);
        right=Math.max(right,x);
      }
      return right-left+1;
    },initial.toString('base64'));
    if (sample.lastLineInk < 36) errors.push(name+' split the trailing unit');
  }
  if (key === 'toggle-work-history') {
    // The fill must meet the single hairline on all four edges.
    sample.edgeColors = await page.evaluate(async png => {
      const image = new Image();
      image.src = 'data:image/png;base64,'+png;
      await image.decode();
      const {width:w, height:h} = image;
      const context = new OffscreenCanvas(w,h).getContext('2d');
      context.drawImage(image,0,0);
      const pixel = (x,y) => [...context.getImageData(x,y,1,1).data];
      // The two-stage title crosses the centre on narrow screens.
      // Sample a blank strip inside the straight right edge instead of its glyphs.
      const inside = w-24;
      return [pixel(inside,h/2), pixel(1,h/2), pixel(w-2,h/2), pixel(inside,1), pixel(inside,h-2)];
    },hover.toString('base64'));
    for (const color of sample.edgeColors) assert.deepEqual(color, sample.edgeColors[0], name+' edge strip');
  }
  if (key.startsWith('copy-')) {
    const hint = page.getByText(key === 'copy-code' ? 'Копировать' : 'Копировать вывод', {exact:true});
    const tip = await box(hint);
    sample.hint = tip;
    // Keep the pointer on the hint for longer than the transcript's reset delay.
    const end = tip.y + tip.height/2;
    await page.mouse.move(x, end, {steps:Math.ceil(Math.abs(end-y)/2)});
    await wait(510);
    await shot(name+'-hint');
    sample.stayed = await hint.isVisible();
    await away();
    await hint.waitFor({state:'detached'});
    if (!sample.stayed) errors.push(name+' closed under the pointer');
    // Cancel before release to exercise pressed geometry without writing to the clipboard.
    await page.mouse.move(x,y);
    await page.mouse.down();
    await wait(80);
    assert.deepEqual(await box(target), clip, key+' moved on press');
    assert.ok(hover.equals(await page.screenshot({clip})), key+' gained a pressed outline');
    await page.mouse.move(2,2);
    await page.mouse.up();
    await wait();
  } else {
    await page.mouse.down();
    await wait(80);
    assert.deepEqual(await box(target), clip, key+' moved on press');
    await shot(name+'-pressed');
    await page.mouse.up();
    // Reverse the disclosure in flight, then compare the settled control with its starting pixels.
    await page.waitForTimeout(70);
    await shot(name+'-during');
    await page.mouse.click(x,y);
    await wait(620);
    await away();
  }
  if (!sample.hoverChanged) errors.push(name+' missing hover');
  assert.deepEqual(await box(target), clip, key+' moved after exit');
  sample.restored = initial.equals(await page.screenshot({clip}));
  if (!sample.restored) errors.push(name+' failed to restore idle pixels');
}

try {
  await fs.mkdir(output,{recursive:true});
  await page.addInitScript(() => {
    window.copies = 0;
    const write = async () => { window.copies++; };
    Object.defineProperty(navigator,'clipboard',{value:{write, writeText:write}});
  });
  await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
  await page.evaluate(() => document.fonts.ready);
  assert.equal(await page.evaluate(()=>devicePixelRatio*visualViewport.scale),1);
  for (const [theme,label] of [['light','Светлая тема'],['dark','Тёмная тема']]) {
    await click(page.getByRole('radio',{name:label}).first());
    for (const [name,title,tag] of pages) {
      if (selected.length && !selected.includes(name)) continue;
      await open(name,title,tag);
      for (const width of [1280,320]) {
        if (width === 320) {
          await page.setViewportSize({width,height:viewport.height});
          await wait(710);
        }
        const frame = theme+'-'+width+'-'+name;
        await inspect(frame, tag);
        if (name === 'WorkHistory') {
          await click(id('step-read'));
          await inspect(frame+'-measure','tool-verify');
          const sibling = await box(id('tool-task'));
          await click(id('tool-verify'));
          await shot(frame+'-caption');
          // The call keeps the complete accessible title on one row. Only
          // the result belongs in the output panel, without a duplicate heading.
          const caption = await id('tool-verify').ariaSnapshot();
          assert.match(caption,/Проверить макет на 320 dp/u);
          assert.equal((await box(id('tool-verify'))).height,24);
          const output = await id('tool-output-verify').ariaSnapshot();
          assert.match(output,/Проверены отступы и переносы строк/u);
          assert.doesNotMatch(output,/Проверить макет/u);
          await click(id('tool-verify'));
          // The accessibility bridge can report the previous output's full
          // height for one update after Compose has already painted its exit.
          await id('tool-output-verify').waitFor({state:'detached'});
          await id('tool-task').evaluate(async (element, y) => {
            for (let frame=0; frame<60 && element.getBoundingClientRect().y!==y; ++frame)
              await new Promise(requestAnimationFrame);
          }, sibling.y);
          assert.deepEqual(await box(id('tool-task')), sibling);
          await inspect(frame+'-call','tool-task');
          await click(id('tool-task'));
          await inspect(frame+'-output','copy-output-task');
          await click(id('tool-task'));
          await click(id('step-read'));
        }
        console.log(frame, JSON.stringify(measurements.at(-1)));
      }
      await page.setViewportSize(viewport);
      await wait(560);
    }
  }
  assert.equal(await page.evaluate(()=>window.copies), 0, 'Cancelled press copied content');
  assert.deepEqual(errors, []);
} catch(error) {
  await shot('failure');
  await fs.writeFile(path.join(output,'failure.txt'), String(error)+'\n'+await live.ariaSnapshot());
  throw error;
} finally {
  await fs.writeFile(path.join(output,'metrics.json'), JSON.stringify({measurements,errors}, null, 2));
  await browser.close();
  await new Promise(done=>server.close(done));
}
