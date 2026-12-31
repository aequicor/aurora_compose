import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from '../../../../../../scripts/web-tests/node_modules/playwright/index.mjs';
import { clickCenter, openCatalogChat, paint, serveDistribution } from '../../../../../../scripts/web-tests/distribution.mjs';
const [target='js', pass='1']=process.argv.slice(2);
const out=path.join('desktopApp/build/visual-gate/ai-chat/attachment','composer-'+target,'pass-'+pass);
const prefix='/aurora_compose/';
const browser=await chromium.launch({headless:true});
const {origin,server}=await serveDistribution(path.resolve('webApp/build/dist',target,'productionExecutable'),prefix);
const page=await browser.newPage({viewport:{width:1280,height:1050},colorScheme:'light',locale:'ru-RU',deviceScaleFactor:1,hasTouch:true});
page.setDefaultTimeout(8500);
const errors=[];
page.on('pageerror',e=>errors.push(String(e)));
const id=name=>page.locator('#'+name).first();
const wait=async(ms=425)=>{await page.waitForTimeout(ms);await paint(page)};
const click=async node=>{await node.waitFor();await clickCenter(page,node);await paint(page)};
const menu=id('chat-action-menu');
await fs.mkdir(out,{recursive:true});
try{
 await page.goto(origin+prefix,{waitUntil:'networkidle',timeout:60000});
 await openCatalogChat(page);
 await page.evaluate(()=>document.fonts.ready);
 for(const theme of ['light','dark']){
  const dir=path.join(out,theme);
  await fs.mkdir(dir,{recursive:true});
  const shot=async key=>{await wait();await page.screenshot({path:path.join(dir,key+'.png')})};
  await click(page.getByRole('radio',{name:theme==='light'?'Светлая тема':'Тёмная тема'}).first()); await wait(850);
  const picker=page.waitForEvent('filechooser');
  await click(id('chat-attach'));
  if(await page.evaluate(()=>!!navigator.clipboard?.read)){
   await wait();await click(page.getByText('Выбрать файл',{exact:true}));
  }
  await (await picker).setFiles({name:'report.md',mimeType:'text/markdown',buffer:Buffer.from('# Aurora')});
  const name=id('file-name');
  await name.filter({hasText:'report.md'}).waitFor();
  await click(id('file-confirm'));
  await name.waitFor({state:'detached'}); await wait();
  const file=id('chat-composer').locator('[id^="open-file-"]').first();
  const item=id('chat-composer').locator('[id^="file-"]:not([id^="file-menu-"])').first();
  const more=id('chat-composer').locator('[id^="file-menu-"]').first();
  const remove=id('chat-composer').locator('[id^="remove-"]').first();
  await file.waitFor();
  await page.mouse.move(2,2);await shot('open');
  const bounds=async()=>Promise.all([item,file,more,remove].map(node=>node.boundingBox()));
  const rects=await bounds();console.log(target,theme,rects);
  await fs.writeFile(path.join(dir,'bounds.json'),JSON.stringify(rects,null,2));
  const [box,action,anchor,close]=rects;
  assert.equal(box.x+box.width-close.x-close.width,4);
  const mid=box.y+box.height/2;
  await page.mouse.move(action.x+80,mid);await shot('share');
  assert.deepEqual(await bounds(),rects);
  await page.mouse.move(box.x+1,mid,{steps:8});await shot('leading');
  await page.mouse.down();await shot('press');await page.mouse.up();
  if (+pass > 0) {
    assert.equal(action.x,box.x);await name.waitFor();await shot('editor');
    await page.keyboard.press('Escape');await name.waitFor({state:'detached'});await wait();
  } else assert.equal(await name.count(),0);
  await page.mouse.move(anchor.x+16,mid,{steps:12});await shot('more');
  await click(more);await menu.waitFor();await shot('menu');
  const panel=await menu.boundingBox();
  assert.ok(panel.x>=0 && panel.y>=0 && panel.x+panel.width<=1280 && panel.y+panel.height<=1050);
  await page.mouse.move(panel.x+20,panel.y+18,{steps:15});await menu.waitFor();
  await page.keyboard.press('ArrowDown');await shot('selected');await page.keyboard.press('Escape');
  await menu.waitFor({state:'detached'});
  await page.mouse.move(2,2);await page.keyboard.press('Shift+Tab');await shot('focus');
  await page.keyboard.press('Tab');await page.keyboard.press('Enter');await menu.waitFor();
  await wait(); await page.mouse.click(2,2); await menu.waitFor({state:'detached'});
  await page.mouse.move(close.x+16,mid,{steps:10});await shot('remove');
  await page.touchscreen.tap(close.x+16,mid);
  await file.waitFor({state:'detached'});await shot('removed');
 }
 assert.deepEqual(errors,[]);
} finally {
 await page.screenshot({path:path.join(out,'last.png')});await fs.writeFile(path.join(out,'last.txt'),await page.locator('body').ariaSnapshot());
 await page.close();await browser.close();server.close();
}
