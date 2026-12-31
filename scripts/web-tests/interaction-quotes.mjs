import fs from 'node:fs/promises';
import path from 'node:path';
import assert from 'node:assert/strict';
import { chromium } from 'playwright';
import { clickCenter, paint, serveDistribution } from './distribution.mjs';
import { interceptDraftClipboard } from './draft-clipboard.mjs';

const browser=await chromium.launch({headless:true});
const root=path.resolve('desktopApp/build/visual-gate/ai-chat/quote');
async function exercise(target, width) {
  const folder=path.join(root, target+'-'+width);
  await fs.mkdir(folder,{recursive:true});
  const prefix='/aurora_compose/';
  const {origin,server}=await serveDistribution(path.resolve('webApp/build/dist',target,'productionExecutable'),prefix);
  const page=await browser.newPage({viewport:{width:1280,height:980},deviceScaleFactor:1,colorScheme:'light',locale:'ru-RU'});
  page.setDefaultTimeout(8000);
  const errors=[];
  page.on('pageerror',e=>errors.push(e.message));
  const wait=async (ms=240)=>{await page.waitForTimeout(ms);await paint(page)};
  const id=name=>page.locator('#'+name).first();
  const click=async node=>{await node.waitFor();await paint(page);await clickCenter(page,node);await wait()};
  const press=async key=>{await page.keyboard.press(key);await wait(70)};
  const shot=async name=>{await paint(page);await page.screenshot({path:path.join(folder,name+'.png')})};
  const box=async node=>{await node.waitFor();const b=await node.boundingBox();assert.ok(b && b.width>0 && b.height>0);return b};
  const dump=async()=>page.locator('#live-preview [id], #live-preview,#toolbar-title,.compose-backing-field:focus').evaluateAll(ns=>ns.map(n=>{
    const {x,y,width,height}=n.getBoundingClientRect();
    return {id:n.id,x,y,width,height,text:n.value??n.textContent?.slice(0,99),desc:n.getAttribute('aria-label'),sel:[n.selectionStart,n.selectionEnd]};
  }));
  const preview=id('live-preview');
  const find=name=>preview.locator('#'+name).first();
  const editor=find('chat-input'), card=find('quote-card'), left=find('quote-before'), right=find('quote-after'), caret=find('quote-caret');
  await interceptDraftClipboard(page);
  try {
    await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
    await id('catalog-search').waitFor({timeout:30000});await wait(450);
    await click(id('catalog-search'));
    await page.keyboard.insertText('ChatReference');await wait(400);
    await click(id('section-Components').getByRole('button',{name:'Цитата в чате',exact:true}));
    await card.waitFor();
    if(width<768) await page.setViewportSize({width,height:1060});
    await wait(650);
    async function until(test,label){
      const until=Date.now()+7000;
      do {
        if(await test())return;
        await wait(84);
      }while(Date.now()<until);
      throw new Error('No matching frame for '+label);
    }
    await until(async()=>{const b=await box(card);return b.x>=0 && b.x+b.width<width && b.y>0},'responsive width');
    await wait(370);
    await shot('initial');

    const trace=[];
    const raw=()=>page.locator('.compose-backing-field:focus').evaluate(el=>el.value ?? el.textContent);
    async function expectText(expected){
      await until(async()=>await raw()===expected,'document '+JSON.stringify(expected));
      trace.push({text:expected});
    }
    const body='Проверка релиза\n\uFFFC\nОсталось проверить **Android**.';
    async function checkEdge(side){
      const origin=await box(card);
      assert.equal(origin.x,(await box(editor)).x,'quote aligns with the first text column');
      const x=side==='left'?origin.x:origin.x+origin.width+4;
      const bottom=origin.y+origin.height;
      await until(async()=>{
        const a=await box(caret);
        return Math.abs(a.x-x)<=1 && Math.abs(a.y+a.height-bottom)<=1 && a.width===1;
      },side+' caret');
      const actual=await box(caret);
      assert.equal(actual.height,24,'caret follows the text line rather than the full quote');
      trace.push({side,origin,actual});
    }
    const initial=await box(card);
    await page.mouse.move(initial.x+21,initial.y+initial.height/2,{steps:7});
    await wait(310);await shot('hover');
    assert.deepEqual(await box(card),initial);
    await click(left);await checkEdge('left');await shot('left');
    await expectText(body);


    async function copyRange(expected,key) {
      const count=await page.evaluate(()=>window.copies.length);
      await press('Control+c');
      await page.waitForFunction(i=>window.copies.length>i,count);
      const text=await page.evaluate(()=>window.copies.at(-1)['text/plain']);
      assert.equal(text,expected,key);
      trace.push({key,text});
    }
    await press('Alt+Shift+ArrowRight');
    await copyRange('> Тесты пройдены','Option+Shift first object');
    await press('Alt+Shift+ArrowRight');
    await copyRange('> Тесты пройдены\nОсталось','Option+Shift next word');
    await wait(240);await shot('word-next');
    await press('Alt+Shift+ArrowRight');
    await copyRange('> Тесты пройдены\nОсталось проверить','Option+Shift second word');
    await press('Alt+Shift+ArrowLeft');
    await copyRange('> Тесты пройдены\nОсталось ','Option+Shift reverse');
    await click(right);await checkEdge('right');
    await press('Control+Shift+ArrowLeft');
    await copyRange('> Тесты пройдены','Ctrl+Shift object');
    await press('Control+Shift+ArrowLeft');
    await copyRange('релиза\n> Тесты пройдены','Ctrl+Shift preceding word');
    await wait();await shot('word-before');
    await click(right);await checkEdge('right');
    await press('Meta+Shift+ArrowLeft');
    await copyRange('> Тесты пройдены','Command+Shift line');
    await click(left);await checkEdge('left');
    await press('Alt+Delete');
    await card.waitFor({state:'detached'});
    await expectText(body.replace('\uFFFC\n',''));
    await press('Control+z');await card.waitFor();await expectText(body);
    await wait(380);
    await click(left);await checkEdge('left');
    await press('Control+a');
    await caret.waitFor({state:'detached'});
    await wait(300);
    const inputBox=await box(editor);
    const quoteBox=await box(card);
    const selected=await page.screenshot({path:path.join(folder,'select-all.png')});
    const band=await page.evaluate(async({png,inputBox,quoteBox})=>{
      const image=new Image();
      image.src='data:image/png;base64,'+png;
      await image.decode();
      const canvas=document.createElement('canvas');
      canvas.width=image.width; canvas.height=image.height;
      const ctx=canvas.getContext('2d',{willReadFrequently:true});
      ctx.drawImage(image,0,0);
      const x=Math.round(inputBox.x)+2;
      const sample=y=>Array.from(ctx.getImageData(x,y,1,1).data).slice(0,3);
      const top=Math.round(quoteBox.y),bottom=Math.round(quoteBox.y+quoteBox.height);
      const face=sample(Math.floor((top+bottom)/2));
      const seam=[top-1,top,top+1,bottom-1,bottom,bottom+1].map(y=>({y,rgb:sample(y)}));
      return {face,seam,unchanged:seam.every(r=>r.rgb.every((v,c)=>Math.abs(v-face[c])<=1))};
    },{png:selected.toString('base64'),inputBox,quoteBox});
    assert.ok(band.unchanged,'Selection has a seam at the inline object '+JSON.stringify(band));
    trace.push({band});
    await press('Shift+ArrowLeft');await wait(270);
    const reduced=await page.screenshot({path:path.join(folder,'shrink.png')});
    assert.ok(!selected.equals(reduced),'The last visible character must leave the selection');
    assert.ok(!/[*]{2}/.test(await editor.textContent()),'Selection exposed a Markdown delimiter');
    await press('Shift+ArrowRight');await wait(270);
    const returned=await page.screenshot({path:path.join(folder,'extend.png')});
    assert.ok(selected.equals(returned),'The same selection must render the same pixels in both directions');
    await click(left);await checkEdge('left');

    await press('ArrowRight');await checkEdge('right');await shot('right');
    await press('ArrowRight');await caret.waitFor({state:'detached'});
    await press('ArrowLeft');await checkEdge('right');
    await press('ArrowLeft');await checkEdge('left');
    await page.keyboard.insertText("До");await expectText(body.replace('\uFFFC','До\n\uFFFC'));
    await wait(300);await shot('typed-before');
    await press('Control+z');await expectText(body);
    await wait(420);await click(right);await checkEdge('right');
    await page.keyboard.insertText("После");await expectText(body.replace('\uFFFC','\uFFFC\nПосле'));
    await wait(380);await shot('typed-after');
    await press('Control+z');await expectText(body);
    await wait(460);await click(left);await checkEdge('left');
    await press('Shift+ArrowRight');await caret.waitFor({state:'detached'});
    await shot('selected');
    await copyRange('> Тесты пройдены','Selected reference');
    const copied=await page.evaluate(()=>window.copies.at(-1));
    assert.ok(copied['text/html']?.includes('Тесты пройдены'));
    assert.ok(!JSON.stringify(copied).includes('\uFFFC'));
    await press('Control+x');
    await card.waitFor({state:'detached'});
    await expectText(body.replace('\uFFFC\n','')); await wait(410);
    await shot('cut');
    await press('Control+z');await expectText(body);await card.waitFor();await wait(420);
    await shot('undo');
    await click(right);await checkEdge('right');
    await press('Backspace');await card.waitFor({state:'detached'});
    await press('Control+z');await card.waitFor();
    await expectText(body);await wait(435);
    await click(find('quote-follow'));
    await editor.waitFor({state:'detached'});await shot('source');
    await click(preview.getByRole('button',{name:'Назад',exact:true}));
    await editor.waitFor();await wait(390);
    await click(right);await checkEdge('right');
    await expectText(body);
    await press('ArrowUp');await caret.waitFor({state:'detached'});
    await press('ArrowDown');await checkEdge('left');
    await press('ArrowDown');await caret.waitFor({state:'detached'});
    await press('ArrowUp');await checkEdge('right');
    assert.equal(await raw(),body);
    assert.deepEqual(await box(card),initial);
    await shot('end');

    // Keep the same field mounted after replacing the last reference.
    const replaceAll=async text=>{
      await press('Control+a');
      await page.keyboard.insertText(text);
      await expectText(text);
      await wait(300);
    };
    await replaceAll('План');
    const sideVisible=await id('catalog-search').isVisible();
    for(const [key,styled] of [
      ['Control+b','**План**'],['Meta+i','*План*'],['Control+u','<u>План</u>'],
      ['Control+Shift+x','~~План~~'],['Meta+Backquote','`План`'],
    ]) {
      await press('Control+a');
      await press(key);
      await expectText(styled);
      assert.equal(await id('catalog-search').isVisible(),sideVisible,'Unexpected sidebar change for '+key);
      if(key==='Control+b')await shot('format-bold');
      await press(key);
      await expectText('План');
    }
    await press('Control+a');
    await press('Control+k');
    await expectText('[План](https://)');
    await page.keyboard.insertText('https://example.org');
    await expectText('[План](https://example.org)');
    await press('Control+End');await shot('format-link');
    await replaceAll('**слово** конец');
    let rect=await box(editor);
    await page.mouse.dblclick(rect.x+6,rect.y+11,{delay:70});
    await wait(350);
    await shot('double-word');
    await page.keyboard.insertText('ответ');
    await expectText('**ответ** конец');
    await press('Control+z');await expectText('**слово** конец');
    await wait(610);
    await replaceAll('первая\nвторая строка\nтретья');
    // The backing input can update a frame before the canvas and its accessibility
    // bounds. Target the centre of the measured three-line block, even after resize.
    await until(async()=>{
      const bounds=await box(editor);
      return Math.abs(bounds.height-72)<=1 && (await editor.textContent()).includes('вторая строка');
    },'three visible editor rows');
    rect=await box(editor);
    await page.mouse.click(rect.x+36,rect.y+rect.height/2,{clickCount:3,delay:65});
    await wait(380);
    await shot('triple-paragraph');
    await page.keyboard.insertText('замена');
    await expectText('первая\nзамена\nтретья');
    await press('Control+z');await expectText('первая\nвторая строка\nтретья');
    await press('Control+a');
    await press('Control+Shift+7');
    await expectText('1. первая\n2. вторая строка\n3. третья');
    await press('Control+z');await expectText('первая\nвторая строка\nтретья');
    await press('Control+Shift+z');await expectText('1. первая\n2. вторая строка\n3. третья');
    await shot('numbered');
    await replaceAll('- [x] готово');
    await press('Shift+Enter');
    await expectText('- [x] готово\n- [ ] ');
    await press('Shift+Enter');
    await expectText('- [x] готово\n');
    await shot('list-done');

    await replaceAll('раз два три');
    await press('Control+End');
    await press('Alt+Backspace');
    await expectText('раз два ');
    await press('Control+z');
    await expectText('раз два три');
    await page.keyboard.down('Shift');
    await page.keyboard.down('Enter');
    await wait(230);
    await page.keyboard.down('Enter');
    await wait(205);
    await page.keyboard.up('Enter');
    await page.keyboard.up('Shift');
    await expectText('раз два три\n');
    await page.keyboard.insertText('после');
    await expectText('раз два три\nпосле');
    await press('Shift+Enter');
    await expectText('раз два три\nпосле\n');
    await shot('two-breaks');


    await fs.writeFile(path.join(folder,'metrics.json'),JSON.stringify({width,target,trace,copied,errors},null,2));
    for(const ext of ['json','txt','png'])await fs.rm(path.join(folder,'failure.'+ext),{force:true});
    console.log('PASS',target,width,'inline editor, both edges, arrow keys, selection, copy/cut, undo, source, formatting, word and paragraph gestures');

    assert.deepEqual(errors,[]);
  }catch(e) {
    console.error(target,width,e,errors);
    await shot("failure").catch(()=>{});
    await fs.writeFile(path.join(folder,"failure.json"),JSON.stringify(await dump(),null,2));
    await fs.writeFile(path.join(folder,"failure.txt"),await page.locator('body').ariaSnapshot());
    process.exitCode=1;
  }finally{
    await page.close();
    await new Promise(done=>server.close(done));
  }
}
try {
  const requested=process.argv.slice(2);
  const targets = requested.length ? requested : ['js','wasmJs'];
  for (const target of targets) {
    assert.ok(['js','wasmJs'].includes(target));
    for (const width of [1280,320]) await exercise(target,width);
  }
} finally { await browser.close(); }
