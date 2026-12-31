const fs = require('node:fs')
const path = require('node:path')
const {chromium} = require(process.env.PLAYWRIGHT_CORE || 'playwright-core')
const out = path.resolve('desktopApp/build/visual-gate/tool-diff')
fs.mkdirSync(out, {recursive: true})

function metrics(el) {
    const root = el.parentElement.parentElement
    const items = [root, ...root.querySelectorAll('*')].map(e => {
        const {x,y,width,height} = e.getBoundingClientRect()
        const s = getComputedStyle(e)
        return {
            tag: e.tagName, text: e.innerText?.slice(0,48), x, y, width, height,
            color: s.color, bg: s.backgroundColor, font: s.fontFamily, size: s.fontSize,
            lineHeight: s.lineHeight, weight: s.fontWeight, display: s.display,
            border: s.border, radius: s.borderRadius, gap: s.gap, letterSpacing: s.letterSpacing,
        }
    })
    return {items, bg: getComputedStyle(document.body).backgroundColor, zoom: devicePixelRatio,
        fonts: [...document.fonts].filter(e => e.status === 'loaded').map(e => e.family)}
}

async function capture() {
    const browser = await chromium.launch({executablePath: process.env.CHROMIUM, headless: true})
    try {
        const p=await browser.newPage({viewport:{width:1440,height:1024},deviceScaleFactor:1,colorScheme:"light"})
        await p.goto('https://beui.dev/components/agents/file-diff',{waitUntil:'domcontentloaded',timeout:45000})
        await p.waitForTimeout(2200)
        await p.evaluate(()=>document.fonts.ready)
        await p.getByRole("button",{name:"Theme",exact:true}).click()
        await p.waitForTimeout(350)
        const light=p.getByText("Light",{exact:true}).first()
        if(await light.isVisible()) await light.click()
        await p.waitForTimeout(4500)
        await p.mouse.move(0,0)
        const header=p.getByRole('button',{name:/src\/runner/})
        await header.scrollIntoViewIfNeeded()
        if(await header.getAttribute('aria-expanded')==='false') await header.click()
        await p.mouse.move(0,0)
        await p.waitForTimeout(950)
        console.log('state',await header.getAttribute('aria-expanded'))
        const dom=await header.evaluate(metrics)
        fs.writeFileSync(out+'/ref.json',JSON.stringify(dom,null,2))
        console.log(dom.bg,dom.fonts)
        await header.locator('../..').screenshot({path:out+'/reference.png'})
        await header.hover()
        await p.waitForTimeout(460)
        await header.locator('../..').screenshot({path:out+'/reference-hover.png'})
        await p.screenshot({path: out + '/web-light.png'})
    } finally {
        await browser.close()
    }
}
capture().catch(error => { console.error(error); process.exitCode = 1 })
