import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, paint, serveDistribution } from './distribution.mjs';

// node scripts/web-tests/interaction-plans.mjs [pass-name] [component names...]
const out = path.resolve('desktopApp/build/visual-gate/ai-chat/interactions/plans', process.argv[2] || 'web');
await fs.mkdir(out, {recursive:true});
const prefix = '/aurora_compose/';
const browser = await chromium.launch({headless:true});
const {origin,server} = await serveDistribution(path.resolve('webApp/build/dist/js/productionExecutable'),prefix);
const viewport = {width:1280,height:1100};
const page = await browser.newPage({viewport,deviceScaleFactor:1,locale:'ru-RU',colorScheme:'light',hasTouch:true});
page.setDefaultTimeout(5000);
const errors = [], results = [];
page.on('pageerror',e=>errors.push(e.message));
const id = name => page.locator('#'+name).first();
const live = id('live-preview');
const control = name => live.locator('#'+name);
const wait = async (ms=340) => { await page.waitForTimeout(ms); await paint(page); };
const away = () => page.mouse.move(2,2);
const key = async name => { await page.keyboard.press(name); await wait(180); };
const click = async node => { await node.waitFor(); await clickCenter(page,node); await wait(); };
const center = b => [b.x+b.width/2,b.y+b.height/2];
const tap = async b => { await page.touchscreen.tap(...center(b)); await wait(650); };
const box = async node => {
  await node.waitFor();
  const b = await node.boundingBox();
  const {width,height} = page.viewportSize();
  assert.ok(b && b.width && b.height && b.x >= 0 && b.y >= 0 &&
    b.x+b.width <= width && b.y+b.height <= height, String(node)+' '+JSON.stringify(b));
  return b;
};
let sample;
const shot = (name,clip) => page.screenshot({path:path.join(out,sample.name+'-'+name+'.png'),clip});
const expect = (ok,note) => { if (!ok) errors.push(sample.name+' '+note); };
const closed = {state:'detached'};

async function resize(width) {
  await page.setViewportSize({...viewport,width});
  // Compose can commit the compact canvas before replacing its wide accessibility bounds.
  for (let i=0; i<20; i++) {
    await wait(100);
    const rect = await live.boundingBox();
    if (rect?.width>0 && rect.x+rect.width<=width && (width===320 || rect.width>320)) {
      await wait(650);
      return;
    }
  }
  throw new Error('Live preview failed to resize to '+width);
}

async function open(code,title) {
  await click(id('catalog-search'));
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.insertText(code);
  const row = id('section-Components').getByRole('button',{name:title,exact:true});
  await row.waitFor();
  await wait(510);
  await click(row);
  await id('toolbar-title').filter({hasText:title}).waitFor();
  await away();
  await wait(600);
}

// Sample the canvas image inside each action, not the transparent accessibility node.
// A task list has a 1 dp outer border and no divider under its expanded header.
async function edges(name, png, border=0, bottom=border) {
  const colors = await page.evaluate(async ({data,border,bottom}) => {
    const image = new Image();
    image.src = 'data:image/png;base64,'+data;
    await image.decode();
    const {width:w,height:h} = image;
    const ctx = new OffscreenCanvas(w,h).getContext('2d');
    ctx.drawImage(image,0,0);
    const rgb = (x,y) => Array.from(ctx.getImageData(x,y,1,1).data).slice(0,3);
    return [rgb(4,h/2),rgb(border,h/2),rgb(w-border-1,h/2),rgb(w/2,border),rgb(w/2,h-bottom-1)];
  }, {data:png.toString('base64'),border,bottom});
  sample[name] = colors;
  for (const pixel of colors.slice(1)) assert.deepEqual(pixel,colors[0],name+' unexpected edge');
}

// During the fold Compose retains clipped rows and sometimes reports an intermediate
// accessibility height after painting the last frame. Locate the actual bottom hairline
// on the blank vertical line through the middle of the header and task list.
async function listHeight(b) {
  const png = await page.screenshot({clip:{x:b.x+Math.floor(b.width/2),y:b.y,width:1,height:208}});
  return page.evaluate(async data => {
    const image = new Image();
    image.src = 'data:image/png;base64,'+data;
    await image.decode();
    const ctx = new OffscreenCanvas(1,image.height).getContext('2d');
    ctx.drawImage(image,0,0);
    const column = new Uint32Array(ctx.getImageData(0,0,1,image.height).data.buffer);
    return column.lastIndexOf(column[0])+1;
  },png.toString('base64'));
}

async function action(node, kind) {
  const list = kind==='list', stream = kind==='stream', item = kind==='item';
  sample.semantics = await node.ariaSnapshot();
  if (list) {
    const row = await box(control('todo-item-inspect'));
    const rest = await shot('passive',row);
    await page.mouse.move(...center(row));
    await wait();
    assert.ok(rest.equals(await shot('passive-hover',row)), 'Passive task gained hover');
    await tap(row);
    assert.ok(rest.equals(await shot('passive-touch',row)), 'Passive task changed on touch');
    await away();
    await wait();
  }
  const b = await box(node);
  sample.bounds = b;
  const frame = state => shot(state,b);
  const state = () => list ? listHeight(b) : id('preview-state').textContent();
  const start = await state();
  if (list) assert.equal(start,(await box(control('todo-example'))).height,'initial card height');
  const idle = await frame('idle');
  await page.mouse.move(...center(b));
  await wait();
  const hover = await frame('hover');
  expect(!idle.equals(hover),'missing hover');
  if (!stream) await edges('hover',hover,list?1:0,0);
  assert.deepEqual(await box(node),b);
  await page.mouse.down();
  await wait(190);
  const pressed = await frame('press');
  if (!stream && !item) expect(hover.equals(pressed),'unexpected press outline');
  assert.equal(await state(),start,'premature activation');
  await away();
  await page.mouse.up();
  await wait(700);
  expect(idle.equals(await frame('cancel')),'cancel did not restore idle pixels');
  await page.mouse.move(...center(b));
  await paint(page);
  await frame('entering');
  await away();
  await paint(page);
  await page.mouse.move(...center(b));
  await wait();
  expect(hover.equals(await frame('return')),'interrupted hover did not settle');
  await page.mouse.down();
  await wait(95);
  await page.mouse.up();
  await away();
  await wait(650);
  const end = await state();
  sample.states = [start,end];
  assert.notEqual(end,start,'release did not activate');
  if (list) assert.equal(end,b.height);
  assert.deepEqual(await box(node),b);
  const released = await frame('release');
  if (kind==='option') await edges('selected',released);
  await key('Tab');
  const tab = await frame('tab');
  await key('Shift+Tab');
  expect(!tab.equals(await frame('backtab')),'missing keyboard focus');
  await key('Enter');
  await wait(560);
  sample.states.push(await state());
  expect(item ? sample.states.at(-1)!==end : sample.states.at(-1)===start,'Enter did not activate');
  if (stream) {
    // The shared reasoning body expands to its full text. Scrolling now belongs
    // to the surrounding page. Neither key may hide a line or fold the panel.
    const body = control('tool-output-thinking');
    const area = await box(body);
    const text = await body.innerText();
    assert.match(text, /Сравниваю две сборки/u);
    assert.match(text, /раскрыть длинную историю/u);
    const top = await shot('home',area);
    await key('End');
    assert.equal(await state(),start);
    assert.equal(await body.innerText(),text);
    await shot('end',await box(body));
    await key('Home');
    assert.equal(await state(),start);
    assert.deepEqual(await box(body),area);
    expect(top.equals(await shot('start',area)),'Home failed to return to start');
  }
  await key('Space');
  await wait(530);
  sample.states.push(await state());
  expect(sample.states.at(-1)===end,'Space did not activate');
  await tap(b);
  sample.states.push(await state());
  expect(sample.states.at(-1)===sample.states[2],'touch did not activate');
  await frame('touch');
  if (list || stream) {
    await page.mouse.click(...center(b));
    await paint(page);
    await shot('folding',{...b,height:list?start:208});
    await page.mouse.click(...center(b));
    await away();
    await wait(750);
    assert.equal(await state(),start,'interrupted disclosure');
    assert.deepEqual(await box(node),b);
    await shot('reopened',await box(live));
  }
  await resize(320);
  const narrow = await box(node);
  sample.compact = narrow;
  await away();
  await wait();
  const compactIdle = await shot('compact-idle',narrow);
  await page.mouse.move(...center(narrow));
  await wait();
  const compactHover = await shot('compact-hover',narrow);
  expect(!compactIdle.equals(compactHover),'compact hover missing');
  assert.deepEqual(await box(node),narrow);
  if (!stream) await edges('compactHover',compactHover,list?1:0,0);
  await away();
  await wait();
  if (item || kind==='option') {
    await click(id(item?'edit-onClick':'edit-enabled'));
    await wait();
    const off = await shot('disabled',narrow);
    await page.mouse.move(...center(narrow));
    await wait();
    expect(off.equals(await shot('disabled-hover',narrow)),'disabled hover');
    await tap(narrow);
    expect(off.equals(await shot('disabled-touch',narrow)),'disabled action');
  }
}

async function streaming() {
  const stream = control('stream-toggle');
  if (!(await control('tool-output-thinking').count())) {
    await click(id('preview-state'));
    await click(id('preview-state-option-1'));
    await wait(560);
  }
  await control('tool-output-thinking').waitFor();
  await action(stream,'stream');
}

async function picker() {
  const menu = id('model-picker');
  const choice = key => menu.locator('#chat-setting-'+key);
  const trigger = control('picker-engine');
  const bar = control('chat-settings');
  const b = await box(trigger);
  sample.bounds = b;
  sample.semantics = await bar.ariaSnapshot();
  const idle = await shot('idle',b);
  for (const name of ['reasoning','model','engine']) {
    const cell = await box(control('picker-'+name));
    await page.mouse.move(...center(cell),{steps:5});
    await wait();
    await edges(name,await shot('hover-'+name,cell));
    await shot('header-'+name,await box(bar));
  }
  const hover = await shot('hover',b);
  expect(!idle.equals(hover),'missing hover');
  await page.mouse.down();
  await wait(120);
  expect(hover.equals(await shot('press',b)),'trigger gained an outline');
  assert.equal(await menu.count(),0);
  await page.mouse.up();
  await choice('remote').waitFor();
  await wait();
  const panel = await box(menu);
  const anchor = await box(bar);
  sample.panel = panel;
  sample.gap = Math.max(panel.y-anchor.y-anchor.height,anchor.y-panel.y-panel.height);
  assert.equal(sample.gap,4);
  const local = await box(choice('local'));
  const remote = await box(choice('remote'));
  const selected = await shot('selected',local);
  const inactive = await shot('inactive',remote);
  await edges('selected',selected);
  await page.mouse.move(...center(local),{steps:24});
  await wait();
  assert.ok(selected.equals(await shot('current-hover',local)),'selected row changed on hover');
  await page.mouse.move(...center(remote),{steps:12});
  await paint(page);
  await shot('entering',panel);
  await page.mouse.move(...center(local));
  await paint(page);
  await page.mouse.move(...center(remote));
  await wait();
  const active = await shot('option-hover',remote);
  assert.ok(!inactive.equals(active),'missing option hover');
  await edges('option',active);
  await page.mouse.down();
  await wait(150);
  assert.ok(active.equals(await shot('option-press',remote)),'option gained an outline');
  await page.mouse.up();
  await choice('fast').waitFor();
  await wait();
  await shot('second',await box(menu));
  await click(id('picker-back'));
  await choice('remote').waitFor();
  await key('Escape');
  await menu.waitFor(closed);
  assert.equal(await bar.ariaSnapshot(),sample.semantics,'Escape applied draft');
  await key('Enter');
  await choice('local').waitFor();
  await key('Tab');
  await shot('tab',panel);
  const focused = await shot('tab-option',local);
  expect(!selected.equals(focused),'Tab focus invisible in popup');
  await key('Shift+Tab');
  expect(selected.equals(await shot('backtab-option',local)),'Shift+Tab left focus behind');
  await key('ArrowDown');
  expect(focused.equals(await shot('arrow-option',local)),'arrow focus differs from Tab');
  await key('Space');
  await choice('fast').waitFor();
  await page.mouse.click(310,85);
  await menu.waitFor(closed);
  await wait();
  assert.equal(await bar.ariaSnapshot(),sample.semantics,'outside click applied draft');
  await tap(b);
  await choice('local').waitFor();
  expect(selected.equals(await shot('touch-current',local)),'touch retained keyboard focus');
  await key('ArrowDown');
  expect(focused.equals(await shot('touch-arrow',local)),'arrow after touch lost focus');
  await key('Escape');
  await menu.waitFor(closed);
  await tap(b);
  await tap(await box(choice('local')));
  await tap(await box(choice('deep')));
  await tap(await box(choice('Расширенное')));
  await menu.waitFor(closed);
  await control('picker-reasoning').filter({hasText:'Расширенное'}).waitFor();
  await click(trigger);
  await resize(320);
  sample.compact = await box(menu);
  await shot('narrow');
  await key('Escape');
  await menu.waitFor(closed);
}

const cases = [
  ['AuroraModelPicker','Выбор модели',picker],
  ['TodoList','Список задач',()=>action(control('todo-example').getByRole('button'),'list')],
  ['AuroraTodoItem','Строка задачи',()=>action(control('todo-item-build'),'item')],
  ['AuroraModelOption','Вариант модели',()=>action(live.getByRole('button',{name:'Локальная модель'}),'option')],
  ['StreamingText','Потоковый текст',streaming],
];

try {
  await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
  await id('catalog-search').waitFor({timeout:30000});
  await page.evaluate(()=>document.fonts.ready);
  assert.equal(await page.evaluate(()=>devicePixelRatio*visualViewport.scale),1);
  for (const [theme,label] of [['light','Светлая тема'],['dark','Тёмная тема']]) {
    await click(page.getByRole('radio',{name:label}).first());
    for (const [code,title,test] of cases) {
      if (process.argv.length>3 && !process.argv.slice(3).includes(code)) continue;
      sample = {name:theme+'-'+code};
      results.push(sample);
      try {
        await open(code,title);
        await test();
      } catch (error) {
        errors.push(sample.name+' '+error);
        console.error(error);
        await shot('failure');
        await fs.writeFile(path.join(out,sample.name+'-failure.txt'),await live.ariaSnapshot());
        await key('Escape');
      }
      if (page.viewportSize().width!==viewport.width) await resize(viewport.width);
      console.log(sample.name,JSON.stringify(sample),errors.filter(e=>e.startsWith(sample.name)));
    }
  }
  assert.ok(results.length,'No matching component tests');
  assert.deepEqual(errors,[]);
} finally {
  await fs.writeFile(path.join(out,'metrics.json'),JSON.stringify({results,errors},null,2));
  await browser.close();
  await new Promise(resolve=>server.close(resolve));
}
