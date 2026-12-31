import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { chromium } from 'playwright';
import { paint, serveDistribution } from './distribution.mjs';

// Run from the repository root against already built distributions:
// node scripts/web-tests/ai-chat.mjs [js|wasmJs] [320|1280|timeline] [--liftoff]
const args = process.argv.slice(2);
const timelineOnly = args.includes('timeline');
const targets = ['js', 'wasmJs'].filter(t => args.includes(t));
const widths = [1280, 320].filter(w => args.includes(String(w)));
if (!targets.length) targets.push('js', 'wasmJs');
if (!widths.length) widths.push(...(timelineOnly ? [1280] : [1280, 320]));
const diagnostic = args.includes('--liftoff') ? 'liftoff' : args.includes('--trace') ? 'trace' : '';
const root = path.resolve('build/reports/ai-chat-web', diagnostic);
const prefix = '/aurora_compose/';
const group = 'Components/ai-chat';
const height = 1050;
// The generated registry is a separate completeness oracle. The actual IDs
// and localized navigation labels below come exclusively from the rendered UI.
const registryPath = process.env.AURORA_CATALOG_INDEX ?? 'shared/build/generated/aurora/catalog/AuroraIndex.kt';
const index = await fs.readFile(registryPath, 'utf8');
const registry = new Map();
for (const [,prefix,id] of index.matchAll(/\.pages\.ai_chat\.((?:\w+\.)*)\w+\.page\.register\("([^"]+)"\)/g)) {
  const nested = prefix.split('.').filter(Boolean).map(part => part.replaceAll('_','-'));
  registry.set(id, [group,...nested].join('/'));
}
assert.ok(registry.size > 0, 'No AI-chat entries in the compiled registry');

async function exercise(browser, target, width, url) {
  const out = path.join(root, target, timelineOnly ? 'timeline' : String(width));
  await fs.mkdir(out, {recursive: true});
  const page = await browser.newPage({viewport: {width, height}, deviceScaleFactor: 1,
    locale: 'ru-RU', colorScheme: 'light'});
  page.setDefaultTimeout(5000);
  const errors = [];
  const report = {target, width, height, diagnostic, errors, cards: [], opened: [], clicks: [], frames: {}, wasm: [], fonts: []};
  page.on('pageerror', err => errors.push(String(err)));
  page.on('response', response => {
    if (response.status() >= 400) errors.push(response.status() + ' ' + response.url());
    const resource = new URL(response.url()).pathname;
    if (resource.endsWith('.wasm') && response.status() === 200) report.wasm.push(resource);
    if (/\.(ttf|otf|woff2?)$/.test(resource) && response.status() === 200) report.fonts.push(resource);
  });
  const id = key => page.locator('[id="' + key + '"]');
  const grid = id('catalog-' + group);
  const modal = id('model-picker');
  const settle = async (ms = 240) => {
    await page.waitForTimeout(ms);
    await paint(page);
  };
  const box = async node => {
    await node.waitFor({state: 'visible'});
    const pos = await node.boundingBox();
    assert.ok(pos && pos.width > 0 && pos.height > 0, String(node));
    return pos;
  };
  async function click(node, relativeX = .5) {
    const b = await box(node);
    const x = b.x + b.width * relativeX, y = b.y + b.height/2;
    const viewport = page.viewportSize();
    assert.ok(x >= 0 && x < viewport.width && y >= 0 && y < viewport.height, 'Offscreen click: ' + node + ' ' + JSON.stringify(b));
    report.clicks.push({target: String(node), x, y, bounds: b});
    await page.mouse.click(x, y);
    await paint(page);
  }
  async function shot(name) {
    await paint(page);
    await page.screenshot({path: path.join(out, name + '.png')});
    report.frames[name] = await page.locator(
      '[id^="picker-"], #chat-settings, #model-picker, #apply-settings, [id^="chat-setting-"], #chat-input'
    ).evaluateAll(nodes => nodes.map(el => {
      const {x, y, width, height} = el.getBoundingClientRect();
      return {id: el.id, text: el.textContent, label: el.getAttribute('aria-label'),
        selected: el.getAttribute('aria-selected'), x, y, width, height};
    }).filter(b => b.width && b.height && b.y < innerHeight && b.y + b.height > 0));
  }
  // Compose updates the accessibility nodes before the last frame of the
  // drawer slide and again when it brings the current leaf into view.
  async function stableRow(node) {
    let last = await box(node), stable = 0;
    // A stationary accessibility frame can sit between the drawer animation
    // and BringIntoViewRequester scrolling the active leaf. Wait through both.
    for (let attempt = 0; attempt < 28; ++attempt) {
      await settle(86);
      const current = await box(node);
      const visible = current.x >= 0 && current.x + current.width <= width;
      const same = ['x', 'y', 'width', 'height'].every(k => current[k] === last[k]);
      stable = visible && same ? stable + 1 : 0;
      if (stable >= 3) return current;
      last = current;
    }
    throw new Error('Moving sidebar target ' + node + ' ' + JSON.stringify(last));
  }
  async function sidebar() {
    const search = id('catalog-search');
    if (width < 768 && !await search.isVisible()) {
      await click(page.getByRole('button', {name: 'Открыть меню', exact: true}));
      await settle(390);
    }
    return width < 768 ? stableRow(search) : box(search);
  }
  // The Compose scroll owner receives wheel events at the actual canvas position.
  // Header and drawer dimensions can change between the catalogue and an article.
  async function reveal(node, area, drawer = false) {
    const inset = drawer ? 48 : 7;
    const low = area.y + 7, high = Math.min(height, area.y + area.height) - inset;
    let reset = false, previous = 0, step = (high - low) * .34;
    const path = [];
    for (let i = 0; i < 18; i++) {
      const rect = await node.boundingBox({timeout: 500}).catch(() => null);
      const b = rect?.height && rect.width ? rect : null;
      if (b && b.height >= 15 && b.y >= low && b.y + b.height <= high) return;
      path.push(b ? [b.y,b.height] : null);
      // Compose clips the topmost row to its viewport. A hidden preceding
      // sibling can have no DOM rectangle at all, especially in the drawer.
      if (!b && !reset) {
        await page.mouse.move(area.x + area.width / 2, (low + high) / 2);
        await page.mouse.wheel(0, -8 * area.height);
        await settle(400);
        reset = true;
        continue;
      }
      const sign = b && b.y + b.height / 2 < (low + high) / 2 ? -1 : 1;
      // A nested drawer can have an empty gutter. Scroll over its content,
      // then shorten the stroke on a reversal to avoid bouncing past the row.
      if (previous && previous !== sign) step = Math.max(45, step / 2);
      previous = sign;
      await page.mouse.move(area.x + area.width/2, (low+high)/2);
      await page.mouse.wheel(0, sign * step);
      await settle(255);
    }
    throw new Error('Cannot reveal ' + node + ' inside ' + JSON.stringify({area,path}));
  }
  async function sideClick(node) {
    const search = await sidebar();
    const top = search.y + search.height;
    const area = {...search, y:top, height:height-top};
    const drawer = width < 768;
    // The accessibility layer can send the wheel's final bounds after the
    // first hover event. Require the pointer to remain over the same leaf
    // before dispatching a single click. Do not retry a navigation.
    let ready = false;
    for (let attempt = 0; attempt < 4 && !ready; attempt++) {
      await reveal(node, area, drawer);
      const b = await stableRow(node);
      if (b.y < top || b.y + b.height > height) continue;
      if (!drawer) {
        ready = true;
      } else {
        await page.mouse.move(b.x + b.width * .4, b.y + b.height / 2);
        const active = await stableRow(node);
        ready = ['x', 'y', 'width', 'height'].every(key => active[key] === b[key]);
      }
    }
    assert.ok(ready, 'Sidebar row did not settle under pointer ' + node);
    await click(node, .4);
    if (width < 768) await id('catalog-search').waitFor({state:'detached'});
    await settle(390);
  }
  async function openGroup(key=group) {
    await sidebar();
    await sideClick(id('group-'+key).getByRole('button').first());
    await id('catalog-'+key).waitFor();
    await settle();
  }
  async function timeline() {
    await page.setViewportSize({width:998,height:648});
    await settle(520);
    const section = id('live-preview');
    const typography = await fs.readFile('uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/tokens/AuroraTypography.kt', 'utf8');
    const browserStyles = typography.slice(typography.indexOf('fun browser('), typography.indexOf('fun heartbeat('));
    const declaredStyles = Object.fromEntries(['titleMedium','label','bodySmall','caption','code'].map(token => {
      const declaration = browserStyles.split('\n').find(line => line.includes(token+' = style('));
      assert.ok(declaration,'Missing browser text token '+token);
      const [,size,lineHeight] = declaration.match(/style\((\d+), (\d+)/);
      return [token,{fontSizeSp:Number(size),lineHeightSp:Number(lineHeight)}];
    }));
    const rows = section.locator('[id="work-history-demo"],[id="work-history-view"],[id="work-history"],' +
      '[id="toggle-work-history"],[id^="step-"],[id^="tool-"],[id^="copy-output-"],[id="chat-code-body"]');
    const measure = async name => {
      await settle(320);
      const png = await page.screenshot({path:path.join(out, 'history-' + name + '.png')});
      const nodes = await rows.evaluateAll(items => items.map(el => {
        const r=el.getBoundingClientRect(), css=getComputedStyle(el);
        return {id:el.id,text:el.textContent,x:r.x,y:r.y,width:r.width,height:r.height,
          accessibilityStyle:{font:css.fontFamily,size:css.fontSize,lineHeight:css.lineHeight,weight:css.fontWeight}};
      }));
      // The Web accessibility bridge does not paint the glyphs. Measure the ink
      // on the captured 1x canvas separately from the DOM's CSS fallback font.
      const result = await page.evaluate(async ({nodes,image}) => {
        const img=new Image();
        img.src='data:image/png;base64,'+image;
        await img.decode();
        const canvas=document.createElement('canvas');
        canvas.width=img.width; canvas.height=img.height;
        const ctx=canvas.getContext('2d');
        ctx.drawImage(img,0,0);
        for(const row of nodes) {
          if(!/^(step-|tool-(read|verify|task)$|toggle-work)/.test(row.id)) continue;
          const left=Math.round(row.x+(row.id.startsWith('step-')?18:row.id.startsWith('tool-')?40:32));
          const top=Math.round(row.y), w=Math.floor(row.width-(left-row.x)-(row.id.startsWith('step-') ? 95 : 8)),h=Math.floor(row.height);
          if(w<=0||h<=0) continue;
          const data=ctx.getImageData(left,top,w,h).data;
          let minX=w,minY=h,maxX=-1,maxY=-1;
          for(let i=0;i<w*h;i++) {
            if(data[i*4]+data[i*4+1]+data[i*4+2] > 475) continue;
            const x=i%w, y=Math.floor(i/w);
            minX=Math.min(minX,x); maxX=Math.max(maxX,x);
            minY=Math.min(minY,y); maxY=Math.max(maxY,y);
          }
          if(maxX>=0) row.ink={x:left+minX,y:top+minY,width:maxX-minX+1,height:maxY-minY+1};
        }
        return {viewport:[innerWidth,innerHeight],density:devicePixelRatio*visualViewport.scale,
          fonts:[...document.fonts].filter(f=>f.status==='loaded').map(f=>f.family),nodes};
      }, {nodes,image:png.toString('base64')});
      assert.equal(result.density,1);
      assert.deepEqual(result.viewport,[998,648]);
      result.fontResources=report.fonts;
      result.sourceTypography = {path:'AuroraTypography.browser', declaredStyles};
      await fs.writeFile(path.join(out,'history-'+name+'.json'),JSON.stringify(result,null,2));
    };
    await measure('initial');
    const headingText = () => section.locator('#toggle-work-history').textContent();
    assert.match(await headingText(), /2 этапа/);
    const answer = section.locator('#stream-response');
    await answer.waitFor();
    assert.ok(await answer.evaluate(node => !node.closest('#work-history-view')));
    await click(id('edit-summary'));
    await settle(550);
    assert.match(await headingText(), /1 этап/);
    const combined = section.locator('#step-plan-thought');
    assert.match(await combined.textContent(), /(?:^|\s)4\s/);
    await click(combined);
    await settle(480);
    await section.locator('[id="tool-task"]').waitFor({timeout: 15000});
    const groupRows = section.locator('[id="tool-plan-thought"], [id="tool-read"], [id="tool-verify"], [id="tool-task"]');
    assert.deepEqual(await groupRows.evaluateAll(nodes => nodes.map(node => node.id)),
      ['tool-plan-thought', 'tool-read', 'tool-verify', 'tool-task']);
    await click(combined);
    await settle(480);
    await measure('combined');
    await click(id('edit-summary'));
    await settle(550);
    assert.match(await headingText(), /2 этапа/);
    await click(section.locator('#toggle-work-history'));
    await settle(400);
    assert.equal(await section.locator('#work-history').count(), 0);
    await answer.waitFor();
    await measure('answer');
    await click(section.locator('#toggle-work-history'));
    await settle(450);
    const panel=section.locator('#work-history-demo');
    // The stacked inspector can push the final tool outside the window. Scroll
    // in the preview gutter, never over an interactive child or the sidebar.
    const pane=await box(section);
    const start=await box(panel);
    const heading=await box(id('toolbar-title'));
    const delta=start.y-(heading.y+heading.height+58);
    if(delta>0) {
      await page.mouse.move(pane.x+6,start.y+12);
      await page.mouse.wheel(0,delta);
      await settle(460);
    }
    await section.locator('#tool-plan-thought').waitFor();
    assert.equal(await section.locator('#step-plan-thought').count(), 0);
    for (const [key, child] of [['step-read','tool-read'],['tool-read','tool-output-read'],
        ['tool-verify','tool-output-verify'],['tool-task','tool-output-task']]) {
      await click(section.locator('[id="'+key+'"]'));
      await page.mouse.move(pane.x+6,start.y+12);
      await section.locator('[id="'+child+'"]').waitFor();
      await settle(300);
      await measure(key);
    }
    await section.locator('#tool-output-task').waitFor();
    await section.locator('#tool-output-verify').waitFor();
    const final = await box(panel);
    assert.ok(final.y >= 0 && final.y+final.height <= 648, JSON.stringify(final));
  }
  async function inventory() {
    await sidebar();
    await sideClick(id('section-Components').getByRole('button').first());
    await id('catalog-Components').waitFor();
    await openGroup();
    await shot('catalog');
    const items = grid.locator('[id^="catalog-card-"]');
    const actual = new Map();
    const area = await box(grid);
    for (let i = 0; i <= registry.size; i++) {
      const cards = await items.evaluateAll(nodes => nodes.map(el => ({
        id: el.id.slice('catalog-card-'.length),
        title: (el.textContent || el.getAttribute('aria-label') || '').trim(),
      })));
      for (const card of cards) actual.set(card.id, card);
      if (actual.size >= registry.size) break;
      await page.mouse.move(area.x + 10, area.y + area.height/2);
      await page.mouse.wheel(0, area.height * .6);
      await settle(190);
    }
    report.cards = [...actual.values()];
    assert.deepEqual([...actual.keys()].sort(), [...registry.keys()].sort(), 'Live grid vs generated AI-chat registry');
    assert.ok(actual.has('model-picker') && report.cards.every(card => card.title && card.id));
    assert.equal(new Set(report.cards.map(card => card.title)).size, registry.size);
    await fs.writeFile(path.join(out, 'catalog.json'), JSON.stringify(report.cards, null, 2));
    for (const key of new Set(registry.values())) {
      if (key === group) continue;
      await openGroup(key);
      const children = id('catalog-'+key).locator('[id^="catalog-card-"]');
      await children.first().waitFor({state:'attached'});
      const ids = await children.evaluateAll(nodes => nodes.map(n => n.id.slice('catalog-card-'.length)));
      const expected = [...registry.keys()].filter(id => registry.get(id) === key);
      assert.deepEqual(ids.sort(),expected.sort(),key);
      await shot('catalog-' + key.split('/').slice(1).join('-'));
    }
    // Route through the observed entries in the sidebar (drawer on compact
    // screens). The final card also checks the caption target in the grid.
    for (const card of report.cards.filter(c => c.id !== 'model-picker')) {
      if (timelineOnly && card.id !== 'work-history') continue;
      const item = id('group-'+registry.get(card.id)).getByRole('button', {name: card.title, exact: true});
      await sideClick(item);
      await id('toolbar-title').filter({hasText:card.title}).waitFor();
      report.opened.push(card.id);
      if (!timelineOnly) await shot('component-' + card.id);
      if (timelineOnly) await timeline();
    }
    if (timelineOnly) return;
    const pickerGroup=registry.get('model-picker');
    await openGroup(pickerGroup);
    const card = id('catalog-card-model-picker');
    await reveal(card, await box(id('catalog-'+pickerGroup)));
    await click(card);
    await id('toolbar-title').filter({hasText: actual.get('model-picker').title}).waitFor();
    await settle(450);
    report.opened.push('model-picker');
    assert.deepEqual([...report.opened].sort(), [...actual.keys()].sort());
  }
  async function wizard(embedded) {
    const base = embedded ? 'chat-' : 'picker-';
    const host = embedded ? id('agent-chat') : id('live-preview');
    const header = host.locator('[id="chat-settings"]');
    const opener = host.locator('[id="picker-engine"]');
    const value = key => host.locator('[id="picker-' + key + '"]');
    const choice = key => modal.locator('[id="chat-setting-' + key + '"]');
    const engine = embedded ? 'studio' : 'local';
    const model = embedded ? 'core' : 'fast';
    const before = embedded ? 'Обычный' : 'Стандартное';
    const after = embedded ? 'Высокий' : 'Расширенное';
    const closed = async () => {
      await modal.waitFor({state: 'detached'});
      await settle(160);
      assert.equal(await id('picker-back').count(), 0);
    };
    const confirmed = async expected => {
      const loc = value('reasoning');
      await loc.waitFor({state:'attached'});
      const text = await loc.evaluate(el => [el.textContent, el.getAttribute('aria-label')].join(' '));
      assert.ok(text.includes(expected), 'Expected ' + expected + ', found ' + text);
    };
    async function step(name, number, key) {
      await choice(key).waitFor();
      await settle(140);
      assert.equal(await modal.count(), 1);
      const panel = await box(modal);
      const bar = await box(header);
      assert.ok(panel.x >= -1 && panel.y >= -1 && panel.x+panel.width <= width+1 &&
        panel.y+panel.height <= height+1, 'Clipped popup ' + JSON.stringify(panel));
      if (embedded && name === 'engine') {
        for (const key of ['engine','model','reasoning']) {
          const r = await box(value(key));
          assert.ok(r.x >= bar.x-1 && r.x+r.width <= bar.x+bar.width+1,
            'The default segment is clipped: '+JSON.stringify({key,r,bar}));
        }
      }
      const gap = Math.max(panel.y-(bar.y+bar.height), bar.y-(panel.y+panel.height));
      assert.ok(Math.abs(gap-4) <= 1, 'Unexpected anchor gap: ' + JSON.stringify({panel,bar,gap}));
      assert.ok((await modal.textContent()).includes(number + ' из 3'), await modal.ariaSnapshot());
      report.headings ??= {};
      report.headings[base+name] = await modal.locator('*').evaluateAll(elements => elements
        .filter(element => !element.children.length && element.textContent)
        .map(element => {
          const {x,y,width,height} = element.getBoundingClientRect();
          return {text:element.textContent,x,y,width,height};
        }));
      await shot(base + name);
    }
    await host.waitFor();
    await closed();
    await confirmed(before);
    await shot(base + 'trigger');
    await click(opener);
    await step('engine', 1, engine);
    await click(choice(engine));
    await step('model', 2, model);
    await click(choice(model));
    await step('reasoning', 3, after);
    await click(id('picker-back'));
    await step('back', 2, model);
    await page.keyboard.press('Escape');
    await closed();
    await confirmed(before);
    await shot(base + 'escape');
    // Esc should give focus back to the original engine trigger, even after Back.
    await page.keyboard.press('Enter');
    await step('reopened', 1, engine);
    await page.keyboard.press('ArrowDown');
    await paint(page);
    await page.keyboard.press('Enter');
    await step('keyboard', 2, model);
    await click(choice(model));
    await step('before-select', 3, after);
    await confirmed(before);
    await click(choice(after));
    await closed();
    await confirmed(after);
    await shot(base + 'confirmed');
    if (embedded) {
      // A model without explicit levels exposes a separate confirmation button.
      await click(value('model'));
      await choice('lite').waitFor();
      await click(choice('lite'));
      await id('apply-settings').waitFor();
      await shot('chat-apply');
      await click(id('apply-settings'));
      await closed();
      await value('model').filter({hasText:'Aurora Mini'}).waitFor();
      await click(id('chat-input'));
      await page.keyboard.insertText('После закрытия');
      await id('chat-input').filter({hasText:'После закрытия'}).waitFor();
      await shot('chat-typing');
    } else {
      await click(id('preview-state'));
      await id('preview-state-option-0').waitFor();
      await page.keyboard.press('Escape');
      await id('preview-state-option-0').waitFor({state:'detached'});
      await closed();
    }
  }
  try {
    await page.goto(url, {waitUntil:'networkidle', timeout:60000});
    const initial = width < 768 ? page.getByRole('button', {name:'Открыть меню', exact:true}) : id('catalog-search');
    await initial.waitFor({timeout:30000});
    await page.evaluate(() => document.fonts.ready);
    await settle(480);
    assert.equal(await page.evaluate(() => devicePixelRatio * visualViewport.scale), 1);
    if (target === 'wasmJs') assert.ok(new Set(report.wasm).size >= 2, 'Expected the application and Skiko Wasm');
    await inventory();
    if (timelineOnly) {
      assert.deepEqual(report.opened,['work-history']);
      assert.deepEqual(errors,[]);
      report.success=true;
      for (const name of ['failure.png','failure.txt']) await fs.rm(path.join(out,name), {force:true});
      console.log('PASS',target,'work-history at 998×648');
      return report;
    }
    await wizard(false);
    await sidebar();
    await click(id('catalog-search'));
    await page.locator('.compose-backing-field:focus').waitFor({state:'attached'});
    await page.keyboard.insertText('AgentChat');
    await settle(540);
    await sideClick(id('section-Composer').getByRole('button', {name:'Агентский чат', exact:true}));
    await id('chat-input').waitFor();
    await settle(450);
    await wizard(true);
    assert.deepEqual(errors, []);
    report.success = true;
    for (const name of ['failure.png','failure.txt']) await fs.rm(path.join(out,name), {force:true});
    console.log('PASS', target, width, report.cards.map(card => card.id).join(', '));
    return report;
  } catch (err) {
    report.failure = String(err);
    await shot('failure').catch(() => {});
    const tree = await page.locator('body').ariaSnapshot().catch(() => '');
    const nodes = await page.locator('[id]').evaluateAll(nodes => nodes.map(el => {
      const {x,y,width,height} = el.getBoundingClientRect();
      return [el.id,el.getAttribute('role'),x,y,width,height,(el.textContent||'').slice(0,100)];
    })).catch(() => []);
    await fs.writeFile(path.join(out,'failure.txt'), String(err)+'\n'+tree+'\n'+nodes.map(n=>n.join('\t')).join('\n'));
    console.error('FAIL',target,width,err);
    process.exitCode = 1;
    return report;
  } finally {
    await fs.writeFile(path.join(out,'metrics.json'),JSON.stringify(report,null,2));
    await page.close();
  }
}

// Diagnostic runs are isolated. The default run exercises stock headless Chromium.
const flags = {
  liftoff: ['--js-flags=--liftoff-only --no-wasm-tier-up --no-wasm-dynamic-tiering'],
  trace: ['--js-flags=--trace-wasm-compilation-times --trace-wasm-inlining'],
};
const browser = await chromium.launch({headless:true, args:flags[diagnostic] || []});
try {
  const reports = await Promise.all(targets.map(async target => {
    const {origin,server} = await serveDistribution(path.resolve('webApp/build/dist', target, 'productionExecutable'),prefix);
    try {
      const runs = [];
      for (const width of widths) runs.push(await exercise(browser,target,width,origin+prefix));
      return runs;
    } finally {
      await new Promise(done => server.close(done));
    }
  }));
  const sets = reports.flat().filter(r=>r.success).map(r => r.cards.map(c => c.id).sort());
  for (const ids of sets.slice(1)) assert.deepEqual(ids,sets[0], 'Catalogues differ across builds or widths');
} finally {
  await browser.close();
}
