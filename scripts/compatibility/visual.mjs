import { chromium } from 'playwright'
import { PNG } from 'pngjs'
import { readFileSync, readdirSync, writeFileSync, mkdirSync, rmSync } from 'node:fs'
import { resolve } from 'node:path'

const root = resolve('../../target/compatibility/corpus')
const out = resolve(root, '../screenshots')
rmSync(out, { force: true, recursive: true })
mkdirSync(out, { recursive: true })
const files = readdirSync(resolve(root, 'inputs'))
  .filter((n) => n.endsWith('.mjml'))
  .sort()
if (files.length < 556) throw Error('Incomplete corpus')
const browser = await chromium.launch({ channel: process.env.CHROME_CHANNEL })
const failures = [],
  counts = {}
// Use a raster fixture so the browser cannot re-rasterize SVG edges at
// different resolutions when the same resource appears at several sizes.
const pixels = new PNG({ width: 160, height: 90 })
for (let y = 0; y < 90; y++)
  for (let x = 0; x < 160; x++) {
    pixels.data.writeUInt32BE(x < 80 && y < 45 ? 0x336699ff : 0xc3dcf0ff, 4 * (160 * y + x))
  }
const tile = PNG.sync.write(pixels)
async function worker(v, width, queue) {
  const ctx = await browser.newContext({
    viewport: { width, height: 720 },
    deviceScaleFactor: 1,
    javaScriptEnabled: false,
    serviceWorkers: 'block',
    reducedMotion: 'reduce',
  })
  await ctx.route('**/*', (route) =>
    route.request().resourceType() === 'image'
      ? route.fulfill({ contentType: 'image/png', body: tile })
      : route.abort(),
  )
  const pages = await Promise.all([ctx.newPage(), ctx.newPage()])
  const key = `v${v}-${width}`
  while (queue.length) {
    const id = queue.pop().slice(0, -5)
    const [ref, java] = await Promise.all(
      ['official', 'java'].map(async (name, i) => {
        const html = readFileSync(resolve(root, name + v, id + '.html'), 'utf8')
        const page = pages[i]
        await page.setContent(html, { waitUntil: 'load' })
        return page.screenshot({ fullPage: true, animations: 'disabled' })
      }),
    )
    counts[key] = (counts[key] ?? 0) + 1
    if (ref.equals(java)) continue
    const a = PNG.sync.read(ref),
      b = PNG.sync.read(java)
    if (a.width === b.width && a.height === b.height && a.data.equals(b.data)) continue
    const file = key + '-' + id
    writeFileSync(resolve(out, file + '-official.png'), ref)
    writeFileSync(resolve(out, file + '-java.png'), java)
    const image = new PNG({ width: Math.max(a.width, b.width), height: Math.max(a.height, b.height) })
    let pixels = 0
    for (let y = 0; y < image.height; y++)
      for (let x = 0; x < image.width; x++) {
        if (
          x >= a.width ||
          x >= b.width ||
          y >= a.height ||
          y >= b.height ||
          a.data.readUInt32LE(4 * (y * a.width + x)) !== b.data.readUInt32LE(4 * (y * b.width + x))
        ) {
          pixels++
          image.data.writeUInt32BE(0xe61142ff, 4 * (y * image.width + x))
        }
      }
    writeFileSync(resolve(out, file + '-diff.png'), PNG.sync.write(image))
    failures.push({ file, pixels })
  }
  await ctx.close()
}
try {
  for (const v of [4, 5])
    for (const width of [375, 1024]) {
      const queue = [...files]
      await Promise.all(
        Array.from({ length: Number(process.env.VISUAL_WORKERS || 4) }, () => worker(v, width, queue)),
      )
      if (queue.length) throw Error('Visual checks did not run')
      console.log('Completed', v, width, files.length, 'cumulative differences', failures.length)
    }
  writeFileSync(
    resolve(out, 'summary.json'),
    JSON.stringify({ browser: browser.version(), counts, failures }, null, 2),
  )
  if (failures.length) process.exitCode = 1
} finally {
  await browser.close()
}
