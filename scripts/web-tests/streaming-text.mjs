import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { serveDistribution, clickCenter, openCatalogChat, paint } from './distribution.mjs';

const targets = process.argv.length > 2 ? process.argv.slice(2) : ['js','wasmJs'];
const prefix = '/aurora_compose/';
const browser = await chromium.launch({ headless: true });
async function verify(target) {
  const out = path.resolve('build/reports/streaming-text', target);
  await fs.mkdir(out, { recursive: true });
  const {origin,server} = await serveDistribution(path.resolve('webApp/build/dist',target,'productionExecutable'),prefix);
  const page = await browser.newPage({ viewport:{width:1366,height:960}, deviceScaleFactor:1, colorScheme:'light' });
  page.setDefaultTimeout(9500);
  const errors = [];
  const metrics = [];
  page.on('pageerror',e=>errors.push(e.message));
  const id = name=>page.locator('#'+name).first();
  const wait = async (n=430)=>{ await page.waitForTimeout(n); await paint(page); };
  const click = async node=>{ await node.waitFor(); await clickCenter(page,node); await wait(); };
  async function capture(key) {
    await paint(page);
    await page.screenshot({path:path.join(out,key+'.png')});
  }
  async function choose(index) {
    await click(id('preview-state'));
    const option = id('preview-state-option-'+index);
    await option.waitFor({state:'attached'});
    const b=await option.boundingBox();
    if (b && b.y>0 && b.y+b.height<=page.viewportSize().height) await click(option);
    else {
      await page.keyboard.press('Home');
      for (let i=0; i<index; i++) {await page.keyboard.press('ArrowDown');await paint(page);}
      await page.keyboard.press('Enter');
    }
    await option.waitFor({state:'detached'});
    await wait(310);
  }
  async function completedHistory(name) {
    await id('chat-send').waitFor({timeout:30000});
    await id('work-result').waitFor({state:'detached'});
    await page.getByText('Заголовок остаётся на месте',{exact:false}).first().waitFor();
    const box = await id('message-result').boundingBox();
    await page.mouse.move(box.x+70,box.y+box.height/2);
    const header = id('toggle-work-result');
    await header.waitFor();
    await wait();
    const title = await header.boundingBox();
    await page.mouse.move(title.x+72,title.y+title.height/2);
    await wait();
    await page.mouse.click(title.x+72,title.y+title.height/2,{clickCount:3,delay:55});
    await wait(700);
    await id('work-result').waitFor();
    assert.ok(Math.abs((await header.boundingBox()).y-title.y)<=1, name+' header moved');
    await capture(name);
  }
  async function track(tag, name, required) {
    const control=id(tag);
    const area = await control.boundingBox();
    assert.ok(area && area.width>0 && area.height>0, 'Missing '+name);
    const x=area.x+Math.min(22,area.width/2), y=area.y+area.height/2;
    const live = name.startsWith('live-');
    await page.mouse.move(x,y,{steps:live ? 1 : 5});
    if (!live) await wait(360);
    const b=await control.boundingBox();
    // Keep the pointer still. Compare actual accessibility bounds at each browser frame.
    await control.evaluate(el=>{
      window.probe=[];
      window.collectFrames=true;
      function sample(){
        const node=el.isConnected?el:el.getRootNode().querySelector?.('#'+el.id);
        const box=node?.getBoundingClientRect();
        window.probe.push(box?[box.x,box.y,box.width,box.height]:null);
        if (window.collectFrames) requestAnimationFrame(sample);
      }
      requestAnimationFrame(sample);
    });
    await page.mouse.down();
    await wait(55);
    await page.mouse.up();
    await page.waitForTimeout(75);
    // Keep screenshot encoding out of the timed part of a live replay.
    if (!live) await capture(name+'-during');
    await wait(live ? 300 : 690);
    const samples=await page.evaluate(()=>{window.collectFrames=false;return window.probe;});
    const end=await control.boundingBox();
    samples.push(end?[end.x,end.y,end.width,end.height]:null);
    const deltas=samples.map(row=>row?[row[0]-b.x,row[1]-b.y]:[Infinity,Infinity]);
    const misses=samples.filter(r=>!r || x<r[0] || x>=r[0]+r[2] || y<r[1] || y>=r[1]+r[3]);
    const maximum=Math.max(...deltas.flat().map(Math.abs));
    metrics.push({name,tag,initial:b,point:[x,y],maximum,misses:misses.length,samples});
    if (!live) await capture(name);
    assert.ok(samples.length>=3 && maximum<=1 && misses.length===0,
      name+' moved '+maximum+'px, pointer missed '+misses.length+'/'+samples.length+' frames');
    if (required) await id(required).waitFor();
  }
  try {
    await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
    await wait();
    // New profiles start at the newest kit component. Also support another catalogue starting page.
    if (!await id('stream-replay').isVisible()) {
      await click(id('catalog-search'));
      await page.keyboard.insertText('StreamingText');
      const row=page.getByText('Потоковый текст',{exact:true}).first();
      await row.waitFor();await wait();await click(row);
    }
    await id('stream-replay').waitFor();
    // Compose merges the running label into the clickable heading on web.
    const state = label => id('preview-state').filter({hasText:label});
    await state('Свёрнуто').waitFor({timeout:15000});
    await page.locator('#tool-output-thinking').nth(1).waitFor({state:'detached'});
    await choose(1);
    await state('Развёрнуто').waitFor();
    await page.locator('#tool-output-thinking').nth(1).waitFor();
    await wait();
    await capture('component');
    const selector=await id('preview-state').boundingBox();
    await track('stream-toggle','closed');
    // The accessibility tree is committed after canvas painting on some Wasm frames.
    await id('preview-state').filter({hasText:'Свёрнуто'}).waitFor();
    await page.locator('#tool-output-thinking').nth(1).waitFor({state:'detached'});
    assert.equal(await page.locator('#tool-output-thinking').count(),1,'only the usage example remains open');
    await page.keyboard.press('Enter');
    await id('preview-state').filter({hasText:'Развёрнуто'}).waitFor();
    await page.locator('#tool-output-thinking').nth(1).waitFor();
    assert.equal(await page.locator('#tool-output-thinking').count(),2);
    await click(id('stream-replay'));
    await state('Идёт передача').waitFor();
    await wait(180);
    await id('tool-preview-thinking').waitFor();
    const partial = await id('tool-preview-thinking').innerText();
    await track('stream-toggle','live-open','tool-output-thinking');
    assert.ok((await id('tool-output-thinking').innerText()).length > partial.length, 'text continues while open');
    await state('Идёт передача').waitFor();
    await track('stream-toggle','live-close','tool-preview-thinking');
    await capture('following');
    await state('Свёрнуто').waitFor({timeout:15000});
    await wait();
    assert.deepEqual(await id('preview-state').boundingBox(), selector);
    await track('stream-toggle','review','tool-output-thinking');
    await page.keyboard.press('End');
    await wait(700);
    await capture('read-end');
    await page.keyboard.press('Home');
    await wait(700);
    await capture('read-start');
    await click(id('edit-markdown'));
    await page.getByText('Сравниваю **две сборки**',{exact:false}).first().waitFor();
    await capture('plain');
    await click(id('edit-markdown'));
    await openCatalogChat(page);
    const reply = id('message-result');
    const rect = await reply.boundingBox();
    await page.mouse.move(rect.x+70,rect.y+32);
    await id('toggle-work-result').waitFor();
    await wait();
    await track('toggle-work-result','history-open','step-compile');
    await track('step-compile','step-open','tool-test');
    await track('tool-test','tool-open','tool-output-test');
    await page.getByText('+ Android',{exact:false}).first().waitFor();
    await track('tool-test','tool-close');
    await id('tool-output-test').waitFor({state:'detached'});
    await track('step-compile','step-close');
    await id('tool-test').waitFor({state:'detached'});
    await track('toggle-work-result','history-close');
    await id('step-compile').waitFor({state:'detached'});
    await choose(19);
    await id('tool-preview-thinking').waitFor();
    await wait(1150);
    await capture('chat-reasoning');
    await click(id('chat-input'));
    await page.keyboard.insertText('Keep this draft');
    await page.getByText('Заголовок остаётся на месте', {exact:false}).first().waitFor({timeout:15000});
    await id('chat-send').waitFor();
    await id('stream-toggle').waitFor({state:'detached'});
    await capture('chat-completed');
    await completedHistory('chat-history');
    await track('stream-toggle','chat-review','tool-output-thinking');
    await id('chat-input').filter({hasText:'Keep this draft'}).waitFor();
    await page.setViewportSize({width:320,height:970});await wait(650);
    await capture('chat-narrow');
    await id('chat-input').filter({hasText:'Keep this draft'}).waitFor();
    await page.setViewportSize({width:1366,height:960});await wait(650);
    await choose(22);
    await id('tool-preview-layout').waitFor();
    await id('tool-preview-themes').waitFor();
    await completedHistory('double-history');
    const summary = page.getByText('На ширине 320 dp заголовок помещается', {exact:false});
    const order = await Promise.all([id('tool-layout'),summary,id('tool-themes'),id('message-text-result')]
      .map(node => node.boundingBox()));
    assert.ok(order.every((box,i)=>box && (!i || order[i-1].y<box.y)), 'Unexpected reasoning order');
    await track('tool-layout','double-first','tool-output-layout');
    await id('tool-preview-themes').waitFor();
    await track('tool-themes','double-second','tool-output-themes');
    await id('tool-output-layout').waitFor();
    await track('toggle-work-result','double-closed');
    await id('work-result').waitFor({state:'detached'});
    assert.deepEqual(errors,[]);
    for (const f of ['failure.png','failure.txt']) await fs.rm(path.join(out,f),{force:true});
    console.log('PASS',target,metrics.length,'toggles',metrics.reduce((n,x)=>n+x.samples.length,0),'measured frames');
  } catch (error) {
    await capture('failure').catch(()=>{});
    await fs.writeFile(path.join(out,'failure.txt'),await page.locator('body').ariaSnapshot());
    console.error('FAIL',target,error.message,errors);
    process.exitCode=1;
  } finally {
    await fs.writeFile(path.join(out,'anchors.json'),JSON.stringify(metrics,null,2)+'\n');
    await page.close();
    await new Promise(resolve=>server.close(resolve));
  }
}
try { for (const target of targets) await verify(target); } finally { await browser.close(); }
