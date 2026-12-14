import { resolve } from 'node:path'
import { readdirSync } from 'node:fs'
import { workspace, core, read, write, normalize, diff } from './shared.mjs'
import beautify from 'js-beautify'
import { generated } from './corpus.mjs'
const { root, reset, render, output } = workspace('corpus')
const golden = resolve('../../mjml-java-core/src/test/resources/golden')
const cases = generated()
if (cases.size < 512 || new Set(cases.values()).size !== cases.size)
  throw Error('Expected 512 unique generated inputs')
const outlook = (html) => html.match(/<!--\[if [^\]]*mso[^\]]*\]>.*?<!\[endif\]-->|<\/?v:[^>]*>/gis) ?? []
for (const name of readdirSync(golden)
  .sort()
  .filter((n) => n.endsWith('.mjml')))
  cases.set('golden-' + name.slice(0, -5), read(resolve(golden, name)))
const input = reset('inputs')
for (const [id, s] of cases) write(resolve(input, id + '.mjml'), s)
let failed = 0
for (const version of [4, 5]) {
  const official = (await import('mjml' + version)).default
  const dir = reset('official' + version)
  const warnings = {},
    differences = {},
    outlookCounts = {}
  render('java' + version, core)
  for (const [id, s] of cases) {
    const result = await official(s, { validationLevel: 'soft', filePath: input })
    // Match the v4 CLI's HTML formatter without using the deprecated core flag.
    if (version === 4)
      result.html = beautify.html(result.html, {
        indent_size: 2,
        wrap_attributes_indent_size: 2,
        max_preserve_newline: 0,
        preserve_newlines: false,
      })
    write(resolve(dir, id + '.html'), result.html)
    if (result.errors.length) warnings[id] = result.errors.map((e) => e.message)
    const compare = (str) => normalize(str, version)
    const ref = compare(result.html),
      java = compare(output('java' + version, id))
    const blocks = outlook(ref)
    outlookCounts[id] = blocks.length
    if (!blocks.length || JSON.stringify(blocks) !== JSON.stringify(outlook(java))) {
      console.error('Outlook markup mismatch', version, id)
      failed++
    }
    const delta = diff(ref, java)
    if (delta) differences[id] = delta
  }
  write(resolve(root, 'diff' + version + '.json'), JSON.stringify(differences, null, 2))
  write(resolve(root, 'warnings' + version + '.json'), JSON.stringify(warnings, null, 2))
  write(resolve(root, 'outlook' + version + '.json'), JSON.stringify(outlookCounts, null, 2))
  const expected = { 'golden-direction-rtl': Array(5).fill('Attribute direction is illegal') }
  if (version === 4)
    expected['golden-social-component'] = Array(4).fill(
      'Attribute border-radius has invalid value: 50% for type Unit, only accepts (px) units and 1 value(s)',
    )
  if (JSON.stringify(warnings) !== JSON.stringify(expected))
    throw Error('Review changed official warnings for v' + version)
  const count = Object.keys(differences).length
  failed += count
  console.log(
    `MJML ${version}: ${cases.size - count}/${cases.size} matched, ${Object.keys(warnings).length} templates with warnings`,
  )
}
if (failed) process.exitCode = 1
