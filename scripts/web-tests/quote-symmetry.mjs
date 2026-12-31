import fs from 'node:fs/promises';
import path from 'node:path';
import assert from 'node:assert/strict';
import { chromium } from 'playwright';
import { clickCenter, paint, serveDistribution } from './distribution.mjs';
import { interceptDraftClipboard } from './draft-clipboard.mjs';

const browser=await chromium.launch({headless:true});
const root=path.resolve('desktopApp/build/visual-gate/ai-chat/quote');
const [pass='local',...targets]=process.argv.slice(2);
assert.ok(/^[\w-]+$/.test(pass));
async function exercise(target, width) {
  const folder=path.join(root, pass+'-'+target+'-'+width);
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

    await documentReady();
    async function documentReady() {
      await page.evaluate(async()=>{await document.fonts.ready;});
      if(width>=768)await click(page.getByRole('radio',{name:'Светлая тема',exact:true}));
      await wait(330);
      assert.equal(await page.evaluate(()=>devicePixelRatio*visualViewport.scale),1);
    }
    const trace=[];
    const record=async name=>{
      await page.mouse.move(3,3);
      await wait(290);
      const png=await page.screenshot({path:path.join(folder,name+'.png')});
      const details=await preview.evaluate(node=>Array.from(node.querySelectorAll('[id]')).map(n=>{
        const st=getComputedStyle(n), {x,y,width,height}=n.getBoundingClientRect();
        return {id:n.id,x,y,width,height,text:n.textContent,selected:n.getAttribute('aria-selected'),
          color:st.color,fill:st.backgroundColor,font:st.font,tracking:st.letterSpacing,line:st.lineHeight,
          boxSizing:st.boxSizing,radius:st.borderRadius,outline:st.border,shadow:st.boxShadow};
      }));
      trace.push({name,bounds:details});
      return png;
    };
    await click(right);
    await press('Control+End');
    await page.keyboard.down('Alt');
    await page.keyboard.down('Shift');
    for(let i=0;i<4;i++)await press('ArrowLeft');
    const text=await record('web-open');
    await press('ArrowLeft');
    const extended=await record('web-share');
    await press('ArrowRight');
    const back=await record('web-back');
    await page.keyboard.up('Shift');await page.keyboard.up('Alt');
    await click(left);
    await press('Alt+Shift+ArrowRight');
    const single=await record('web-quote');
    await press('Alt+Shift+ArrowRight');
    const next=await record('web-word');
    await press('Alt+Shift+ArrowLeft');
    const returned=await record('web-quote-back');
    const resources=await page.evaluate(()=>({fonts:performance.getEntriesByType('resource').map(r=>r.name.split('/').pop()).filter(n=>/ttf|woff/.test(n)),scale:devicePixelRatio*visualViewport.scale}));
    const result={target,width,resources,trace,errors,changed:!extended.equals(text)&&!next.equals(single),both:[text.equals(back),single.equals(returned)]};
    await fs.writeFile(path.join(folder,'trace.json'),JSON.stringify(result,null,2));
    console.log('symmetry',target,width,result.changed,result.both);
    assert.ok(result.changed&&result.both.every(Boolean),'Round trip left/right is not symmetric');

    assert.deepEqual(errors,[]);

    // Copying is part of the round trip. The next arrow must extend the
    // original selection instead of starting from the end of the string.
    const quote='> Тесты пройдены';
    const following='Осталось проверить **Android**.';
    const preceding='Проверка релиза';
    const clipboard=[];
    async function verify(key,expected) {
      const count=await page.evaluate(()=>window.copies.length);
      await press(key);
      await page.waitForFunction(i=>window.copies.length>i,count);
      await wait(150);
      const writes=await page.evaluate(i=>window.copies.slice(i),count);
      const selection=await page.evaluate(()=>String(getSelection()));
      clipboard.push({key,expected,writes,selection});
      await fs.writeFile(path.join(folder,'clipboard.json'),JSON.stringify(clipboard,null,2));
      if(key.endsWith('+c')){
        assert.equal(selection,expected.replace(quote,'\uFFFC'),'Copy changed the draft selection');
      }
      assert.equal(writes.length,1,'One clipboard write per gesture');
      const payload=writes[0];
      assert.equal(payload['text/plain'],expected,key);
      assert.ok(payload['text/html'],key+' should include rich text');
      assert.ok(!JSON.stringify(payload).includes('\uFFFC'),key+' leaked the object marker');
      if(expected.includes('**Android**'))assert.match(payload['text/html'],/<strong>Android<\/strong>/);
      if(expected.includes(quote))assert.match(payload['text/html'],/Тесты пройдены/);
      const markdown=payload['text/markdown']??payload['web text/markdown'];
      if(markdown!=null)assert.equal(markdown,expected);
    }
    const apple=await page.evaluate(()=>/Macintosh|iPhone|iPad/.test(navigator.userAgent));
    const nativeKey=apple?'Meta':'Control';
    const wordKey=apple?'Alt':'Control';
    async function word(right) {await press(wordKey+'+Shift+'+(right?'ArrowRight':'ArrowLeft'))}
    await click(right);
    await press('Control+End');
    for(let i=0;i<5;i++)await word(false);
    await word(true);
    await verify(nativeKey+'+c',following);
    await word(false);
    await verify(nativeKey+'+c',quote+'\n'+following);
    await word(true);
    await verify((apple?'Control':'Meta')+'+c',following);
    await click(left);
    await press('Control+Home');
    for(let i=0;i<3;i++)await word(true);
    await word(false);
    await verify(nativeKey+'+c',preceding);
    await word(true);
    await verify(nativeKey+'+c',preceding+'\n'+quote);
    await click(left);
    await word(true);await word(true);await word(false);
    await verify(nativeKey+'+c',quote);
    // A denied clipboard operation must never delete a reference.
    await page.evaluate(()=>{window.rejectDraftCut=true});
    await press(nativeKey+'+x');await wait(340);
    await shot('denied');
    assert.ok(await card.isVisible(),'A failed cut removed the reference');
    assert.equal(await page.evaluate(()=>String(getSelection())),'\uFFFC','A failed cut collapsed the range');
    await page.evaluate(()=>{window.rejectDraftCut=false});
    await verify(nativeKey+'+x',quote);
    await card.waitFor({state:'detached'});
    await press('Control+z');await card.waitFor();
    await verify(nativeKey+'+c',quote);
    assert.deepEqual(errors,[]);
    console.log('clipboard',target,width,clipboard.length,'ranges, copy, cut and undo verified');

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
  if(!targets.length)targets.push('js','wasmJs');
  for (const target of targets) {
    assert.ok(['js','wasmJs'].includes(target));
    for (const width of [1280,320]) await exercise(target,width);
  }
} finally { await browser.close(); }
