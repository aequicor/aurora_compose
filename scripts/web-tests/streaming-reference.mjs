import {chromium} from 'playwright';
import fs from 'node:fs/promises';
import path from 'node:path';
const out=path.resolve('desktopApp/build/visual-gate/streaming-text');
await fs.mkdir(out,{recursive:true});
const browser=await chromium.launch({headless:true});
const page=await browser.newPage({viewport:{width:1366,height:960},deviceScaleFactor:1,colorScheme:'light'});
page.setDefaultTimeout(10500);
const target='https://beui.dev/components/agents/agent-activity';
const demo=page.locator('[data-content="text"][data-state]').first();
try{
const res=await page.goto(target,{waitUntil:'domcontentloaded',timeout:45000});
console.log(res.status(), await page.title());
await page.evaluate(()=>document.fonts.ready);
await page.waitForTimeout(1900);
const theme=page.getByRole('button',{name:'Theme',exact:true}); await theme.click(); await page.waitForTimeout(350);
console.log('theme',await page.evaluate(()=>document.documentElement.className));
const light=page.getByText("Light",{exact:true}).first();
if(await light.isVisible())await light.click();
await page.waitForTimeout(600); await page.evaluate(()=>document.fonts.ready);
const shell=demo.locator('..');
console.log('after',await page.evaluate(()=>document.documentElement.className), await demo.boundingBox());
if(await page.evaluate(()=>document.documentElement.classList.contains('dark'))){
 await fs.writeFile(path.join(out,'theme-probe.txt'),await page.locator('body').ariaSnapshot());
 await page.screenshot({path:path.join(out,'theme-probe.png')}); throw Error('Theme still dark');
}
async function shot(name) {
 const metrics=await shell.evaluate(outer=>{
  const rect=e=>e.getBoundingClientRect().toJSON();
  const props=['display','font','fontFamily','fontWeight','fontSize','lineHeight','letterSpacing','color','backgroundColor','backgroundImage','maskImage','border','borderRadius','boxShadow','padding','margin','gap','width','height','opacity','animation','overflowY','transform','clipPath','boxSizing','maxHeight','maxWidth','textRendering','fontFeatureSettings','fontVariationSettings'];
  function metric(el){if(!el)return null;const style=getComputedStyle(el);return {bounds:rect(el),scrollTop:el.scrollTop,props:Object.fromEntries(props.map(p=>[p,style[p]]))}}
  const root=outer.querySelector('[data-content=text]'); const label=root.firstElementChild;
  const region=root.querySelector('[role=region]');const list=region.querySelector('[role=list]');
  const rows=Array.from(list.children).map(el=>{const child=el.firstElementChild;const range=document.createRange(); range.selectNodeContents(child); return {...metric(child),row:metric(el),label:el.textContent,lines:[...range.getClientRects()].map(r=>r.toJSON())}});
  return {theme:document.documentElement.className,scale:visualViewport.scale,dpr:devicePixelRatio,fonts:[...document.fonts].filter(f=>f.status=='loaded').map(f=>[f.family,f.weight]),surface:metric(outer.parentElement),outer:metric(outer),root:metric(root),state:root.dataset.state,trigger:metric(label),heading:metric(label.querySelector('span')),label:label.innerText,chevron:metric(label.querySelector('svg')),region:metric(region),viewport:metric(region.firstElementChild),list:metric(list),replay:metric(outer.querySelector('button:last-child')),rows};
 });
 await fs.writeFile(path.join(out,name+'.json'),JSON.stringify(metrics,null,2));
 await page.screenshot({path:path.join(out,name+'.png')});
 console.log(name, metrics.state, metrics.trigger.bounds.height, metrics.viewport.bounds.height, metrics.list.bounds.height, metrics.viewport.scrollTop,metrics.rows.length);
}
const replay=shell.getByRole("button",{name:'Replay',exact:true});
await replay.click();await page.mouse.move(8,487);await page.waitForTimeout(1050);await shot("web-working");
await page.waitForTimeout(4050);await shot("web-following");
await page.locator('[data-content="text"][data-state="closed"]').first().waitFor({timeout:16000});
await page.waitForTimeout(810);await shot("web-closed");
const trigger=demo.getByRole('button');await trigger.click();await page.mouse.move(8,487);await page.waitForTimeout(1100);
await shot("web-open"); await trigger.hover(); await page.waitForTimeout(650); await shot("web-share");
await page.mouse.move(590,421);await page.mouse.wheel(0,450);await page.waitForTimeout(720);await shot("web-bottom");
await trigger.focus();await page.keyboard.press("Enter");await page.waitForTimeout(740);await page.keyboard.press("Space");await page.waitForTimeout(740);await page.mouse.move(8,487);await shot("web-reopen");
await page.emulateMedia({reducedMotion:'reduce'});await page.waitForTimeout(800);await shot("web-reduced");
await page.setViewportSize({width:375,height:820});await page.waitForTimeout(660);await shot("web-narrow");

const files=(await fs.readdir(out)).filter(n=>/^web-.*\.(json|png)$/.test(n)).sort();
const {createHash}=await import('node:crypto');
const hashes={};
for (const filename of files){
 const contents=await fs.readFile(path.join(out,filename));
 hashes[filename]=createHash('sha256').update(contents).digest('hex');
}
const original=JSON.parse(await fs.readFile(path.join(out,'web-open.json'),'utf8'));
if(original.dpr!==1||original.scale!==1||original.theme!=='light'||original.rows.length<1)throw Error('Incomplete reference');
await fs.writeFile(path.join(out,'stream.txt'),original.rows.map(r=>r.label).join('\n'));
await fs.writeFile(path.join(out,'reference.json'),JSON.stringify(hashes,null,2)+'\n');
}finally {await browser.close()}
