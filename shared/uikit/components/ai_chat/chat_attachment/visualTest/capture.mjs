import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from '../../../../../../scripts/web-tests/node_modules/playwright/index.mjs';
import { clickCenter, paint, serveDistribution } from '../../../../../../scripts/web-tests/distribution.mjs';
const [target='js', run='pass-1', scale='1'] = process.argv.slice(2);
const out = path.join('desktopApp/build/visual-gate/ai-chat/attachment', target+'-'+scale, run);
await fs.mkdir(out,{recursive:true});
const prefix='/aurora_compose/';
const browser=await chromium.launch({headless:true});
const {origin, server}=await serveDistribution(path.resolve('webApp/build/dist',target,'productionExecutable'), prefix);
const page=await browser.newPage({viewport:{width:1280,height:920}, colorScheme:'light',locale:'ru-RU',deviceScaleFactor:+scale});
const errors=[], fonts=[];
page.on('pageerror',e=>errors.push(String(e)));
page.on('response',r=>{if (/\.ttf|\.otf/.test(r.url())) fonts.push(r.url())});
page.setDefaultTimeout(5000);
const id=name=>page.locator('#'+name).first();
const wait=async (ms=500)=>{await page.waitForTimeout(ms); await paint(page)};
const shot=async name=>{await page.screenshot({path:path.join(out,name+'.png')})};
const choose=async name=>{const n=id(name);await n.waitFor(); await clickCenter(page,n)};
const move=async (name,steps=8)=>{const b=await id(name).boundingBox();await page.mouse.move(b.x+b.width/2,b.y+b.height/2,{steps})};
try{
 await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
 await page.evaluate(()=>document.fonts.ready); await id('catalog-search').waitFor({timeout:30000}); await wait();
 await clickCenter(page,page.getByRole('radio',{name:'Светлая тема'}).first()); await wait();
 await choose('catalog-search'); await wait(100); await page.keyboard.insertText('AuroraChatAttachment'); await wait();
 await clickCenter(page,page.getByRole('button',{name:'Вложение чата',exact:true}).first()); await wait(750);
 await id('file-doc').first().waitFor();
 for (const theme of ['light','dark']) {
  if (theme==='dark') {await clickCenter(page,page.getByRole('radio',{name:'Тёмная тема'}).first()); await wait(780);}
  const name=theme+'/web-';
  await fs.mkdir(path.join(out,theme), {recursive:true});
  const menu=id('chat-action-menu'), open='open-file-doc', more='file-menu-doc', remove='remove-doc';
  const geometry = async key=>id(key).evaluate(el=>{
   const {fontFamily,fontSize,fontWeight,letterSpacing,lineHeight,border,borderRadius,color,boxShadow,backgroundColor}=getComputedStyle(el);
   return {key:el.id,box:el.getBoundingClientRect().toJSON(), fontFamily,fontSize,fontWeight,letterSpacing,lineHeight,border,borderRadius,color,boxShadow,backgroundColor,role:el.role,text:el.textContent}
  });
  const capture=async (state,ms=420)=>{await wait(ms);await shot(name+state)};
  await page.mouse.move(3,3); await capture('open');
  const meta=await page.evaluate(()=>({dpr:devicePixelRatio,zoom:visualViewport.scale,fonts:[...document.fonts].map(f=>f.family)}));
  assert.equal(meta.zoom,1);assert.equal(meta.dpr,+scale);
  meta.assets=fonts;
  meta.card=await Promise.all(['file-doc',open,more,remove].map(geometry));
  console.log(theme,meta.card.map(({box})=>[box.x,box.y,box.width,box.height]));
  await move(open); await capture('share');
  await page.mouse.down(); await capture('press');
  await page.mouse.up(); await capture('release');
  await page.getByText('# Aurora',{exact:true}).first().waitFor();
  await choose(open);await wait();
  await page.mouse.move(3,3);await capture('leave');
  await move(more);await capture('more',260);
  await choose(more);await menu.waitFor();await capture('menu');
  meta.menu=await geometry('chat-action-menu');
  await fs.writeFile(path.join(out,theme,'metrics.json'),JSON.stringify(meta,null,2));
  await move('chat-action-menu',22);await menu.waitFor();
  await page.keyboard.press('ArrowDown');await capture('selected');
  await page.keyboard.press('Escape');await menu.waitFor({state:'detached'});
  await page.mouse.move(3,3);await page.keyboard.press('Shift+Tab');await capture('focus');
  await page.keyboard.press('Tab'); await page.keyboard.press('Enter');
  await menu.waitFor(); await wait(); await page.mouse.click(3,3);await menu.waitFor({state:'detached'});
  await move(remove);await capture('remove',250);await choose(remove);
  await capture('removed');
  assert.equal(await id(remove).count(),0);
  await clickCenter(page,page.getByRole('button',{name:'Прикрепить к сообщению'}).first());
  await id(remove).waitFor();await wait();
 }
 assert.deepEqual(errors,[]);
}finally{
 await shot('last'); await fs.writeFile(path.join(out,'last.txt'),await page.locator('body').ariaSnapshot());
 await page.close(); await browser.close();server.close();
}
