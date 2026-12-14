import { existsSync } from 'node:fs'
import { resolve } from 'node:path'
import { workspace, core, read, write, normalize, diff } from './shared.mjs'
const { root, reset, render, output } = workspace('parser')

const page = (body, head = '') => `<mjml><mj-head>${head}</mj-head><mj-body>${body}</mj-body></mjml>`
const col = (content) => `<mj-section><mj-column>${content}</mj-column></mj-section>`
const text = '<mj-text>Example</mj-text>'
const cases = {
  'empty-input': '',
  'wrong-root': '<html><body>Example</body></html>',
  'missing-body': '<mjml><mj-head/></mjml>',
  'unclosed-body': '<mjml><mj-body><mj-section/>',
  'unclosed-column': '<mjml><mj-body><mj-section><mj-column></mj-section></mj-body></mjml>',
  'unclosed-text': page(col('<mj-text>Example')),
  unquoted: page(col('<mj-text align=right>Example</mj-text>')),
  'duplicate-attribute': page(col('<mj-text align="right" align="left">Example</mj-text>')),
  'adjacent-attributes': page(col('<mj-text align="right"color="#667788">Example</mj-text>')),
  'illegal-attribute': page(col('<mj-text invalid="yes">Example</mj-text>')),
  'illegal-value': page(col('<mj-text align="above">Example</mj-text>')),
  'wrong-unit': page(col('<mj-spacer height="3em"/>')),
  'unknown-tag': page(col('<mj-example/>')),
  'bad-nesting': page(text),
  'nested-section': page(col('<mj-section/>')),
  entities: page(col('<mj-text>&amp; &copy; &#169; &#x1F600; &nbsp;</mj-text>')),
  'attribute-entity': page(col('<mj-button href="https://example.org/?a=1&amp;b=2">Open</mj-button>')),
  emoji: page(col('<mj-text>🌍 Ελληνικά مرحبا</mj-text>')),
  comment: page('<!-- one -->' + col('<!-- two -->' + text), '<!-- head -->'),
  'text-comment': page(col('<mj-text>one <!-- note --> two</mj-text>')),
  whitespace: page(col('<mj-text>First   <b>second</b>\n  third</mj-text>')),
  'raw-html': page(col('<mj-raw><tr><td>Unwrapped</td></tr></mj-raw>')),
  include: page('<mj-include path="one.inc"/>'),
  'nested-include': page('<mj-include path="two.inc"/>'),
  'html-include': page(col('<mj-include path="fragment.html" type="html"/>')),
  'missing-include': page('<mj-include path="missing.inc"/>'),
}
for (const [id, selector] of Object.entries({
  class: '.sample div',
  child: 'td.sample > div',
  attribute: '[class="sample"] div',
  grouped: '.other, .sample div',
  unmatched: '.absent',
  pseudo: '.sample:hover',
})) {
  cases['css-' + id] = page(
    col('<mj-text css-class="sample">Example</mj-text>'),
    `<mj-style inline="inline">${selector} {letter-spacing: 3px;}</mj-style>`,
  )
}
const dir = reset('inputs')
write(resolve(dir, 'one.inc'), col(text))
write(resolve(dir, 'two.inc'), '<mj-include path="one.inc"/>')
write(resolve(dir, 'fragment.html'), '<tr><td>From HTML</td></tr>')
for (const [id, s] of Object.entries(cases)) write(resolve(dir, id + '.mjml'), s)
const summary = {},
  evidence = {}
for (const v of [4, 5]) {
  const official = (await import('mjml' + v)).default
  const refs = reset('official' + v)
  render('java' + v, core)
  for (const [id, s] of Object.entries(cases)) {
    const key = 'v' + v + '/' + id
    const opts = { filePath: dir, includePath: [dir], ignoreIncludes: false }
    const error = resolve(root, 'java' + v, id + '.error')
    const java = existsSync(error) ? null : output('java' + v, id)
    let ref = null,
      errors = [],
      strict = 'accepted'
    try {
      const result = await official(s, { ...opts, validationLevel: 'soft' })
      ref = result.html
      errors = result.errors.map((e) => e.message)
      write(resolve(refs, id + '.html'), ref)
    } catch (e) {
      errors = [e.message]
    }
    try {
      await official(s, { ...opts, validationLevel: 'strict' })
    } catch {
      strict = 'rejected'
    }
    const delta = ref !== null && java !== null ? diff(normalize(ref, 5), normalize(java, 5)) : null
    // Juice puts new declarations first, while Java appends them. Verify the
    // matched element and value separately so a selector regression still fails.
    if (id.startsWith('css-') && !['css-unmatched', 'css-pseudo'].includes(id)) {
      for (const html of [ref, java]) {
        if (!/<div[^>]*style="[^"]*letter-spacing:\s*3px;[^"]*"[^>]*>\s*Example/.test(html))
          throw Error('Inline declaration missing on expected div for ' + key)
      }
    }
    summary[key] = {
      soft: ref === null ? 'rejected' : errors.length ? 'warning' : 'accepted',
      strict,
      java: java === null ? read(error).split(' ')[0] : 'accepted',
      html: java === null || ref === null ? 'n/a' : delta ? 'different' : 'match',
    }
    evidence[key] = { errors, javaError: java === null ? read(error) : null, delta }
  }
}
write(resolve(root, 'details.json'), JSON.stringify(evidence, null, 2))
const report = JSON.stringify(summary, null, 2) + '\n'
write(resolve(root, 'parser.json'), report)
console.log(Object.keys(summary).length, 'parser comparisons')
if (report !== read('parser.json'))
  throw Error('Parser results changed. Review target/compatibility/parser/.')
