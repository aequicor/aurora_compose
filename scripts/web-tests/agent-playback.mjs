import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { serveDistribution, clickCenter, openCatalogChat, paint } from './distribution.mjs';

// Local gallery scenario only. No terminal, browser or network operation from
// the recorded conversation is executed. Only the sandbox receives input.
const requested=process.argv.slice(2);
const targets=requested.length ? requested : ['js','wasmJs'];
const browser=await chromium.launch({headless:true});
const prefix='/aurora_compose/';
async function test(target) {
  assert.ok(['js','wasmJs'].includes(target));
  const {origin,server}=await serveDistribution(path.resolve('webApp/build/dist',target,'productionExecutable'),prefix);
  const out=path.resolve('desktopApp/build/visual-gate/ai-chat/notes',target);
  await fs.mkdir(out,{recursive:true});
  const page=await browser.newPage({viewport:{width:1180,height:924},deviceScaleFactor:1,colorScheme:'light',locale:'ru-RU'});
  const errors=[], frames=[];
  page.on('pageerror',e=>errors.push(e.message));
  page.on('request',req=>{if(/https?:/.test(req.url())&&!req.url().startsWith(origin+'/')) errors.push(req.url());});
  page.setDefaultTimeout(12000);
  const id=tag=>page.locator('#'+tag).first();
  const wait=async(ms=365)=>{await page.waitForTimeout(ms);await paint(page)};
  const click=async (loc,delay)=>{await loc.waitFor();await paint(page);await clickCenter(page,loc);await wait(delay);};
  const screen=async(name)=>{
    await page.mouse.move(2,2);await wait(350);
    await page.screenshot({path:path.join(out,name+'.png')});
    const marks=await page.locator('#agent-chat [id]').evaluateAll(nodes=>nodes.map(node=>{
      const {x,y,width,height}=node.getBoundingClientRect();
      return {id:node.id,x,y,width,height};
    }).filter(r=>r.height&&r.y+r.height>0&&r.y<innerHeight));
    const controls=await id('notes-controls').ariaSnapshot();
    frames.push({name,controls,marks,time:Date.now()});
  };
  try {
    await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
    await openCatalogChat(page);
    await click(page.getByRole('button',{name:'Свернуть панель',exact:true}).first(),1500);
    await click(page.getByRole('button',{name:'Развернуть экран',exact:true}),1100);
    await page.getByText('К документации',{exact:true}).waitFor();
    await click(id('preview-state'));
    // Reveal the end of the catalog, then activate the named scenario. The last row can change.
    await page.keyboard.press('End');
    await wait(300);
    await click(page.getByText('AI mock', {exact: true}).last(), 450);
    await id('notes-progress').waitFor();
    await wait(750);
    const status=()=>id('notes-progress').textContent();
    const at=async n=>id('notes-progress').filter({hasText:new RegExp('^'+n+' / 35$')}).waitFor();
    await at(1);
    const header=await id('notes-play').boundingBox();
    await screen('start');
    await click(id('chat-input'));
    await page.keyboard.insertText('Проверь ещё и пустой запрос.');
    const draft=id('chat-input').filter({hasText:'пустой запрос'});
    await draft.waitFor();
    for(let i=1;i<=35;i++){
      await at(i);
      assert.deepEqual(await id('notes-play').boundingBox(),header,'Changing label moved the player');
      await screen('step-'+String(i).padStart(2,'0'));
      if(i<35)await click(id('notes-next'),280);
    }
    await click(id('notes-finish'),1300);
    const final=id('agent-chat').filter({hasText:'21/21'});
    await final.waitFor();
    await draft.waitFor();
    await screen('end');
    await click(id('notes-play'),190);
    await click(id('notes-play'),275);
    await id('notes-controls').getByRole('button',{name:'Продолжить',exact:true}).waitFor();
    await at(1);
    const paused=await status();
    await wait(1900);assert.equal(await status(),paused);
    await draft.waitFor();
    await screen('pause');
    await click(id('notes-speed'),120);await click(id('notes-speed'),120);
    await id('notes-speed').filter({hasText:'4×'}).waitFor();
    await click(id('notes-play'),120);
    await id('notes-controls').getByRole('button',{name:'Пауза',exact:true}).waitFor();
    // The browser accessibility tree is under the Compose shadow root.
    // Use the same locator for both the 35 manual steps and automatic playback.
    await id('notes-progress').filter({hasText:new RegExp('^'+paused+'$')})
      .waitFor({state:'detached', timeout: 15000});
    assert.notEqual(await status(),paused);
    await click(id('chat-stop'),710);
    await id('chat-send').waitFor();
    await id('notes-controls').getByRole('button',{name:'Продолжить',exact:true}).waitFor();
    const stopped=await status();
    await wait(1300);assert.equal(await status(),stopped);
    await draft.waitFor();await screen('stopped');
    await click(id('notes-play'),1200);
    await id('notes-progress').filter({hasText:new RegExp('^'+stopped+'$')}).waitFor({state:'detached'});
    assert.notEqual(await status(),stopped);
    await click(id('notes-finish'),850);await final.waitFor();
    await page.setViewportSize({width:320,height:900});await wait(1270);
    await final.waitFor();await draft.waitFor();await screen('compact');
    assert.deepEqual(errors,[]);
    assert.equal(frames.filter(f=>f.name.startsWith('step-')).length,35);
    console.log('PASS',target,frames.length,'screens, 35 steps, finish, replay, pause, speed, stop and resume, draft, resize');
    for(const f of ['failure.png','failure.txt'])await fs.rm(path.join(out,f),{force:true});
  }catch(e) {
    await page.screenshot({path:path.join(out,'failure.png')}).catch(()=>{});
    await fs.writeFile(path.join(out,'failure.txt'),await page.locator('body').ariaSnapshot().catch(()=>''));
    console.error('FAIL',target,e,errors);process.exitCode=1;
  }finally {
    await fs.writeFile(path.join(out,'frames.json'),JSON.stringify({target,frames,errors},null,2));
    await page.close();
    await new Promise(done=>server.close(done));
  }
}
try {for(const target of targets)await test(target);}
finally {await browser.close();}
