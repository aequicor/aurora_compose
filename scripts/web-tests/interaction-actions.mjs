import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { clickCenter, openCatalogChat, paint, serveDistribution } from './distribution.mjs';

// From the project root, after :webApp:jsBrowserDistribution:
// node scripts/web-tests/interaction-actions.mjs [--contrast]
const prefix = '/aurora_compose/';
const contrastOnly = process.argv.includes('--contrast');
const folder = path.resolve('desktopApp/build/visual-gate/ai-chat/interactions/actions',contrastOnly?'contrast':'');
const browser = await chromium.launch({ headless: true });
const {origin, server} = await serveDistribution(path.resolve('webApp/build/dist/js/productionExecutable'), prefix);
const failures = [], results = {};
const page = await browser.newPage({ viewport: {width:1280,height:1050}, deviceScaleFactor:1, colorScheme:'light',hasTouch:true });
page.setDefaultTimeout(6000);
page.on('pageerror', error => failures.push(String(error)));
const wait = async (ms=330) => { await page.waitForTimeout(ms); await paint(page); };
const id = name => page.locator('#' + name).first();
const live = id('live-preview');
const menu = id('chat-action-menu');
let theme;
const shot = async (name,clip) => page.screenshot({clip,path:path.join(folder, theme+'-'+name+'.png')});
const box = async node => { await node.waitFor(); const b = await node.boundingBox(); assert.ok(b?.width && b.height, String(node)); return b; };
const center = b => [b.x+b.width/2,b.y+b.height/2];
const move = async (node,steps=6) => page.mouse.move(...center(await box(node)), {steps});
const expect = (pass, note) => { if(!pass) failures.push(theme+' '+note); };
const key = async name => { await page.keyboard.press(name); await wait(175); };
const click = async node => { await clickCenter(page,node); await wait(); };

async function mixedMenu() {
  const bubble = await box(id('message-result'));
  await page.mouse.click(bubble.x+112,bubble.y+20,{button:'right'});
  await menu.waitFor();
  await wait();
  const panel = await box(menu);
  const first = menu.getByText('Ответить',{exact:true});
  const second = menu.getByText('Копировать текст',{exact:true});
  const sample = async row => page.screenshot({clip:{x:panel.x+9, y:Math.floor(center(await box(row))[1]), width:2,height:2}});
  const idle = await sample(first);
  async function active(name,expected) {
    await shot('mixed-'+name,panel);
    const mask=[!idle.equals(await sample(first)), !idle.equals(await sample(second))].map(Number).join('');
    results[theme+'-'+name]=mask;
    expect(mask===expected, name+' '+mask+' ≠ '+expected);
  }
  await active('initial','00');
  await key('ArrowDown');
  await active('arrow','01');
  await move(first); await wait();
  await active('pointer','10');
  await key('End');
  await active('end','01');
  await move(second); await wait();
  await active('last','01');
  await key('Home');
  await active('home','10');
  await key('Escape');
  await menu.waitFor({state:'detached'});
}
const component = {
  'request-option': ['AuroraRequestOption', 'Вариант ответа', 'Краткое резюме'],
  'message-action-item': ['AuroraMessageActionItem', 'Пункт действия сообщения', 'Сохранить сообщение'],
  'suggestion-item': ['AuroraSuggestionItem','Строка подсказки','#suggestion-sample'],
  'chat-suggestions': ['AuroraChatSuggestions','Подсказки чата','#suggestion-diff','#suggestion-doc','#chat-suggestions'],
  'agent-request': ['AuroraAgentRequest','Запрос агента','#answer-option-0','#answer-option-1','#chat-request'],
  'message-actions': ['AuroraMessageActions','Действия с сообщением','#message-actions-demo'],
  'chat-message': ['AuroraChatMessage','Сообщение чата','#message-demo'],
};
const popup = {state:'detached'};
const neutral = async () => { await page.mouse.move(309,96); };
const around = (b,space=9) => ({x:b.x-space,y:b.y-space,width:b.width+space*2,height:b.height+space*2});
const same = (a,b) => ['x','y','width','height'].every(key=>Math.abs(a[key]-b[key])<=1);

// Read the visible Compose pixels, not the CSS of Chromium's accessibility overlay.
// Median samples ignore the preview grid showing through a translucent action.
async function measure(png,clip,b,name) {
  const textStart = name==='message-action-item'?8:name.includes('suggest')?34:28;
  return page.evaluate(async ({data,x,y,w,h,textStart}) => {
    const image = new Image();
    image.src='data:image/png;base64,'+data;
    await image.decode();
    const canvas = document.createElement('canvas');
    canvas.width=image.width; canvas.height=image.height;
    const ctx=canvas.getContext('2d');
    ctx.drawImage(image,0,0);
    const pixels=ctx.getImageData(x,y,w,h).data;
    const rgb=(i,j)=>[0,1,2].map(k=>pixels[4*(j*w+i)+k]);
    const median=(i,j,dx,dy)=>[0,1,2].map(k=>[-2,-1,0,1,2].map(n=>rgb(i+n*dx,j+n*dy)[k]).sort((a,b)=>a-b)[2]);
    const mid=Math.floor(h/2), half=Math.floor(w/2);
    const fill=median(4,mid,0,1);
    const edges=[median(0,mid,0,1),median(w-1,mid,0,1),median(half,0,1,0),median(half,h-1,1,0)];
    const edgeDelta=Math.max(...edges.flatMap(color=>color.map((v,i)=>Math.abs(v-fill[i]))));
    const light=c=>c.reduce((sum,v,i)=>{
      const s=v/255;
      return sum+[.2126,.7152,.0722][i]*(s<=.04045?s/12.92:((s+.055)/1.055)**2.4);
    },.05);
    const bg=light(fill);
    let contrast=1, top=h, bottom=-1;
    for(let j=0;j<h;j++) for(let i=textStart;i<w-7;i++) {
      const ratio=light(rgb(i,j))/bg;
      const c=Math.max(ratio,1/ratio);
      if(c>3) { top=Math.min(top,j); bottom=Math.max(bottom,j); }
      contrast=Math.max(contrast,c);
    }
    return {fill,edgeDelta,contrast:Number(contrast.toFixed(2)),top,bottom};
  }, {data:png.toString('base64'),x:b.x-clip.x,y:b.y-clip.y,w:b.width,h:b.height,textStart});
}

async function open(name) {
  const [code,title,...nodes] = component[name];
  const search = id('catalog-search');
  await clickCenter(page,search);
  await page.locator('.compose-backing-field:focus').waitFor({state:'attached'});
  await paint(page);
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.insertText(code);
  const row = id('section-Components').getByRole('button',{name:title,exact:true});
  await row.waitFor();
  await wait(420);
  await clickCenter(page,row);
  await id('toolbar-title').filter({hasText:title}).waitFor();
  await neutral();
  await wait(545);
  return nodes.map(s => s.startsWith('#') ? live.locator(s).first() :
      live.getByText(s,{exact:true}).first());
}

async function testRow(name,[node,next,group=node]) {
  const b = await box(node);
  const clip = around(await box(group),group===node?10:18);
  const frame = async state => shot(name+'-'+state,clip);
  const rest = await frame('rest');
  await move(node);
  await wait();
  const hover = await frame('hover');
  const plain=await measure(rest,clip,b,name);
  const active=await measure(hover,clip,b,name);
  expect(active.edgeDelta<=3,name+' hover fill does not reach the edge');
  expect(Math.abs(active.top-plain.top)<=1 && Math.abs(active.bottom-plain.bottom)<=1,name+' text shifts on hover');
  expect(!rest.equals(hover),name+' missing hover');
  expect(same(b,await box(node)),name+' moves on hover');
  await page.mouse.down();
  await wait(150);
  await frame('press');
  await neutral();
  await page.mouse.up();
  await wait(580);
  const cancel = await frame('cancel');
  expect(rest.equals(cancel),name+' drag outside must restore pixels');
  await move(node,1); await paint(page);
  await frame('reentry');
  await neutral(); await paint(page);
  await move(node,1); await wait();
  expect(hover.equals(await frame('return')),name+' hover interrupted');
  if(next) {
    await move(next,11);
    await wait();
    expect(!hover.equals(await frame('sibling')),name+' must move hover to sibling');
    expect(same(b,await box(node)),name+' shifts when hovering sibling');
    await move(node);
    await wait();
  }
  await page.mouse.down();
  await page.mouse.up();
  await neutral(); await wait(630);
  const released = await frame('released');
  expect(same(b,await box(node)),name+' moves after activation');
  expect(!rest.equals(released),name+' missing activation');
  await key('Tab');
  const tab = await frame('tab');
  await key('Shift+Tab');
  expect(!tab.equals(await frame('backtab')),name+' missing keyboard focus');
  if(next) {
    await page.touchscreen.tap(...center(await box(next)));
    await wait(570);
    expect(!released.equals(await frame('touch')),name+' missing touch activation');
  } else {
    await key('Enter');
    await wait();
    await frame('enter');
  }
  results[theme+'-'+name] = {bounds:b,clip,plain,active,semantics:await node.ariaSnapshot()};
  if(name==='agent-request') {
    await move(live.locator('#question-next'));
    await wait();
    await frame('next');
    await click(live.locator('#question-next'));
    const answer=live.locator('#question-answer');
    await click(answer);
    await page.locator('.compose-backing-field:focus').waitFor({state:'attached'});
    await page.keyboard.insertText('Smoke');
    await answer.filter({hasText:'Smoke'}).waitFor();
    await key('Escape');
    await shot(name+'-escape',around(await box(group),18));
    await click(live.locator('#question-back'));
    await node.waitFor();
    await wait();
    expect(same(b,await box(node)),name+' moved after returning to the first question');
  }
}

async function testMenu(name,[node]) {
  const inMessage = name==='chat-message';
  const button = inMessage?live.locator('#message-menu-demo'):node;
  const b = await box(node);
  const clip = around(await box(inMessage?live.locator('#chat-message-demo'):node),20);
  const frame = async state => shot(name+'-'+state,clip);
  const rest = await frame('rest');
  await move(button,1); await wait(830);
  // Only the transcript hides the shortcut until the badge appears.
  if (inMessage) {
    expect(await menu.count()===0,name+' wrongly opens on initial hover');
    await move(node); await wait(820);
    expect(!rest.equals(await frame('body')),name+' missing trigger');
    await move(button,14);
  }
  await menu.waitFor();
  await paint(page);
  await shot(name+'-opening',around(await box(menu),16));
  await wait();
  const p = await box(menu);
  await move(menu,10);
  await wait();
  await shot(name+'-hover',around(p));
  expect(p.x>=0 && p.y>=0 && p.x+p.width<=1280 && p.y+p.height<=1050,name+' popup exceeds viewport');
  expect(same(p,await box(menu)),name+' popup moves under pointer');
  await neutral();
  await menu.waitFor(popup);
  await wait(630);
  expect(rest.equals(await frame('exit')),name+' hover did not return to rest');
  if (!inMessage) {
    // A touch opens the focusable variant with no intervening hover.
    await page.touchscreen.tap(...center(await box(button)));
    await menu.waitFor();
    await wait();
    await shot(name+'-touch',around(await box(menu)));
    await key('Escape');
    await menu.waitFor(popup);
    await key('Enter');
    await menu.waitFor();
    await wait();
    await shot(name+'-keyboard',around(p));
    await page.mouse.click(309,96);
  }
  await menu.waitFor(popup);
  await wait(630);
  expect(same(b,await box(node)),name+' trigger moves');
  expect(rest.equals(await frame('closed')),name+' trigger did not return to rest');
  results[theme+'-'+name] = {bounds:b,menu:p,semantics:await button.ariaSnapshot()};
}

async function destructive(button) {
  const tap = async node => { await page.touchscreen.tap(...center(await box(node))); await wait(480); };
  await tap(button);
  await tap(menu);
  await menu.waitFor(popup);
  await tap(button);
  const remove = menu.getByText('Убрать из сохранённых',{exact:true});
  const b = await box(remove);
  const clip = around(await box(menu));
  const sample = async state => {
    const measured = await measure(await shot('destructive-'+state,clip),clip,b,'menu-label');
    expect(measured.contrast>=4.5,'destructive '+state+' contrast '+measured.contrast);
    return measured;
  };
  const plain = await sample('rest');
  await move(remove); await wait();
  const active = await sample('hover');
  results[theme+'-destructive']={bounds:b,plain,active};
  await tap(remove);
  await menu.waitFor(popup);
}

try {
  await fs.mkdir(folder,{recursive:true});
  await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
  await openCatalogChat(page);
  await page.evaluate(()=>document.fonts.ready);
  assert.equal(await page.evaluate(()=>devicePixelRatio*visualViewport.scale),1);
  const selectTheme = tone =>
    click(page.getByRole('radio',{name:tone==='light'?'Светлая тема':'Тёмная тема'}).first());
  if (!contrastOnly) {
    for (theme of ['light','dark']) {
      await selectTheme(theme);
      await wait(550);
      await mixedMenu();
    }
  }
  for (const name of contrastOnly ? [] : Object.keys(component)) {
    console.log('Testing',name);
    for (theme of ['light','dark']) {
      try {
        await selectTheme(theme);
        const nodes=await open(name);
        if (['message-actions','chat-message'].includes(name)) await testMenu(name,nodes);
        else await testRow(name,nodes);
      } catch(error) {
        console.error(error);
        failures.push(theme+' '+name+' '+error);
        await shot(name+'-failure');
        await fs.writeFile(path.join(folder,theme+'-'+name+'-failure.txt'),await live.ariaSnapshot());
        await key('Escape');
        break;
      }
    }
  }
  const [button]=await open('message-actions');
  for(const palette of ['Classic','Monochrome']) {
    await click(id('palette-menu'));
    await click(id('palette-'+palette));
    for(const tone of ['light','dark']) {
      theme=palette+'-'+tone;
      await selectTheme(tone);
      await neutral();
      await wait(480);
      await destructive(button);
    }
  }
} catch (error) {
  failures.push(String(error));
  await shot('failure');
  await fs.writeFile(path.join(folder,'failure.txt'),await page.locator('body').ariaSnapshot());
} finally {
  await browser.close();
  await new Promise(done=>server.close(done));
  await fs.writeFile(path.join(folder,'metrics.json'),JSON.stringify({results,failures},null,2));
}
console.log(results);
assert.deepEqual(failures,[]);
