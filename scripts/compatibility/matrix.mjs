import { readFileSync } from 'node:fs'
import { execFileSync } from 'node:child_process'
import { createRequire } from 'node:module'
import { resolve } from 'node:path'
import { workspace, core, write, normalize, diff } from './shared.mjs'
const { root, reset, render, output } = workspace('matrix')

const require = createRequire(import.meta.url)
const rows = [
  [
    'version',
    'component',
    'kind',
    'name',
    'type',
    'official default',
    'Java declared default',
    'probe',
    'result',
  ],
]
const text = '<mj-text>Probe</mj-text>'
const col = `<mj-column>${text}</mj-column>`
const section = `<mj-section>${col}</mj-section>`
const img = '<mj-carousel-image src="https://example.org/a.png"/>'
const url = 'https://example.org/sample'
const defaults = {
  'mj-image': { src: url, href: url },
  'mj-button': { href: url },
  'mj-font': { name: 'Probe', href: url },
  'mj-carousel-image': { src: url, href: url },
  'mj-social-element': { name: 'facebook', href: url },
  'mj-navbar-link': { href: url },
  'mj-navbar': { hamburger: 'hamburger' },
  'mj-hero': {
    height: '200px',
    'background-height': '200px',
    'background-width': '600px',
    'background-url': url,
  },
  'mj-html-attribute': { name: 'data-probe' },
  'mj-selector': { path: 'td' },
}
const children = {
  'mj-body': section,
  'mj-wrapper': section.repeat(2),
  'mj-section': col.repeat(2),
  'mj-column': text,
  'mj-group': col.repeat(2),
  'mj-hero': text,
  'mj-attributes': '<mj-text color="#822222"/>',
  'mj-social': '<mj-social-element name="facebook" href="https://example.org">Follow</mj-social-element>',
  'mj-accordion':
    '<mj-accordion-element><mj-accordion-title>Title</mj-accordion-title><mj-accordion-text>Body</mj-accordion-text></mj-accordion-element>',
  'mj-accordion-element':
    '<mj-accordion-title>Title</mj-accordion-title><mj-accordion-text>Body</mj-accordion-text>',
  'mj-navbar': '<mj-navbar-link href="https://example.org/home">Home</mj-navbar-link>',
  'mj-carousel': img.repeat(2),
  'mj-table': '<tr><td>Probe</td></tr>',
  'mj-style': 'td {color: red;}',
  'mj-head': '<mj-title>Probe</mj-title>',
  'mj-html-attributes':
    '<mj-selector path="td"><mj-html-attribute name="data-probe">yes</mj-html-attribute></mj-selector>',
  'mj-selector': '<mj-html-attribute name="data-probe">yes</mj-html-attribute>',
}
const parents = {
  'mj-column': 'mj-section',
  'mj-group': 'mj-section',
  'mj-social-element': 'mj-social',
  'mj-carousel-image': 'mj-carousel',
  'mj-navbar-link': 'mj-navbar',
  'mj-accordion-element': 'mj-accordion',
  'mj-accordion-text': 'mj-accordion-element',
  'mj-accordion-title': 'mj-accordion-element',
  'mj-selector': 'mj-html-attributes',
  'mj-html-attribute': 'mj-selector',
}
const heads = [
  'mj-attributes',
  'mj-title',
  'mj-breakpoint',
  'mj-preview',
  'mj-font',
  'mj-html-attributes',
  'mj-style',
]
function tag(name, attrs = {}, content = children[name]) {
  const kv = Object.entries({ ...defaults[name], ...attrs })
    .filter(([, v]) => v !== null)
    .map(([k, v]) => ` ${k}="${v}"`)
    .join('')
  if (
    content == null &&
    ['mj-image', 'mj-divider', 'mj-spacer', 'mj-carousel-image', 'mj-breakpoint', 'mj-font'].includes(name)
  )
    return `<${name}${kv}/>`
  return `<${name}${kv}>${content ?? 'Probe'}</${name}>`
}
function wrap(name, content) {
  if (name === 'mjml') return content
  if (name === 'mj-body') return `<mjml>${content}</mjml>`
  if (name === 'mj-head') return `<mjml>${content}<mj-body>${section}</mj-body></mjml>`
  const parent =
    parents[name] ??
    (heads.includes(name)
      ? 'mj-head'
      : ['mj-section', 'mj-hero', 'mj-wrapper'].includes(name)
        ? 'mj-body'
        : 'mj-column')
  const html = wrap(parent, tag(parent, {}, content))
  return name === 'mj-font' ? html.replace(text, '<mj-text font-family="Probe">Probe</mj-text>') : html
}
function value(tag, key, type, def) {
  if (key === 'mode') return tag === 'mj-hero' ? 'fluid-height' : 'vertical'
  if (key === 'name') return tag === 'mj-social-element' ? 'linkedin' : 'sample'
  if (type.startsWith('enum'))
    return type
      .slice(5, -1)
      .split(',')
      .find((x) => x && x !== def)
  if (type === 'color') return '#123456'
  if (type.startsWith('unit')) return key === 'width' ? '320px' : '17px'
  if (type === 'integer') return '7'
  if (type === 'boolean') return 'true'
  if (/url|src|href|^(left|right)-icon$/.test(key)) return url + '2'
  if (/border(-top|-bottom|-left|-right)?$/.test(key)) return '2px solid #334455'
  if (key.endsWith('radius')) return '12px'
  if (key.endsWith('family')) return 'Arial'
  return (
    {
      hamburger: 'hamburger',
      inline: 'inline',
      target: '_self',
      rel: 'nofollow',
      'font-weight': 'bold',
      'font-style': 'italic',
      'text-decoration': 'underline',
      'text-transform': 'lowercase',
      'text-align': 'right',
      'background-position': 'left top',
      'background-size': 'cover',
      'background-position-x': 'left',
      'background-position-y': 'bottom',
      'border-style': 'dashed',
      width: '220px',
      height: '130px',
    }[key] ?? 'sample'
  )
}
// Some properties need another setting to take effect. Compare each of these
// against the same context with only the property under test removed.
function context(name, key) {
  if (name === 'mj-column' && key.startsWith('inner-')) return { padding: '12px' }
  if (['mj-section', 'mj-wrapper'].includes(name) && /^background-(position|repeat|size)/.test(key))
    return { 'background-url': url }
  if (name === 'mj-navbar' && key === 'hamburger') return { hamburger: null }
  return {}
}
for (const v of [4, 5]) {
  const mjml = require('mjml' + v)
  const local = createRequire(require.resolve('mjml' + v))
  const { components } = local('mjml-core')
  const { dependencies } = local('mjml-validator')
  const registry = {}
  const lines = execFileSync('java', ['-cp', root + ':' + core, 'Registry', 'V' + v], { encoding: 'utf8' })
  for (const line of lines.trimEnd().split('\n')) {
    const [tag, key, val] = line.split('\t')
    registry[tag] ??= {}
    if (key) registry[tag][key] = val ?? ''
  }
  const probes = [],
    input = reset('inputs'),
    details = {}
  function probe(name, kind, key, source, type = '', def = '', java = '', sample = '') {
    const id = `${name}-${kind}-${key}`
    write(resolve(input, id + '.mjml'), source)
    probes.push({ id, source, row: [v, name, kind, key, type, def, java, sample] })
  }
  for (const name of Object.keys(components).sort()) {
    const attrs = components[name].allowedAttributes ?? {}
    const defs = components[name].defaultAttributes ?? {}
    if (!registry[name]) throw Error('Missing Java factory ' + name)
    probe(name, 'component', 'default', wrap(name, tag(name)))
    const keys = new Set([...Object.keys(attrs), ...Object.keys(defs), ...Object.keys(registry[name])])
    for (const key of [...keys].sort()) {
      if (!(key in attrs)) {
        rows.push([v, name, 'extra default', key, '', defs[key], registry[name][key], '', 'metadata only'])
        continue
      }
      const sample = value(name, key, attrs[key], defs[key])
      const settings = context(name, key)
      if (Object.keys(settings).length) probe(name, 'control', key, wrap(name, tag(name, settings)))
      probe(
        name,
        'attribute',
        key,
        wrap(name, tag(name, { ...settings, [key]: sample })),
        attrs[key],
        defs[key],
        registry[name][key],
        sample,
      )
    }
  }
  for (const name of Object.keys(registry)) if (!components[name]) throw Error('Java-only factory ' + name)
  for (const [parent, list] of Object.entries(dependencies).sort()) {
    for (const child of list) {
      const childName = typeof child === 'string' ? child : 'mj-text'
      const suffix = parent === 'mjml' && child !== 'mj-body' ? tag('mj-body') : ''
      probe(
        parent,
        'child',
        typeof child === 'string' ? child : 'wildcard',
        wrap(parent, tag(parent, {}, tag(childName) + suffix)),
        String(child),
      )
    }
  }
  probe(
    'mj-wrapper',
    'nested',
    'section-background',
    '<mjml><mj-body><mj-wrapper background-url="bg.png" background-position-x="left"><mj-section background-url="section.png" background-position-y="bottom"><mj-column/></mj-section></mj-wrapper></mj-body></mjml>',
  )
  render('java' + v, core)
  const baseline = {}
  for (const { source, row, id } of probes) {
    const { html, errors } = await mjml(source, { validationLevel: 'soft' })
    const ref = normalize(html, 5),
      java = normalize(output('java' + v, id), 5)
    const [, name, kind, key] = row
    if (kind === 'control') {
      if (ref !== java || errors.length) throw Error('Control probe failed: ' + id + ' ' + diff(ref, java))
      baseline[id] = [ref, java]
      continue
    }
    const control = baseline[name + '-control-' + key] ?? baseline[name]
    if (kind === 'component') baseline[name] = [ref, java]
    const unchanged = kind === 'attribute' && ref === control[0]
    const status = errors.length
      ? 'validation warning'
      : ref === java
        ? unchanged
          ? 'no reference change'
          : 'match'
        : kind === 'attribute' && java === control[1] && !unchanged
          ? 'no Java change'
          : 'different'
    if (kind === 'child' && key === 'mj-raw' && ref !== java && ref.replace(' Probe <', ' Probe<') !== java)
      throw Error('Raw text differs beyond the known trailing space: ' + id)
    if (
      id === 'mj-raw-attribute-position' &&
      (!java.startsWith('Probe ') || !ref.startsWith('<!doctype html>'))
    )
      throw Error('File-start handling changed')
    if (
      id === 'mj-style-attribute-inline' &&
      ![java, ref].every((html) => /<td style="[^"]*color: red;/.test(html))
    )
      throw Error('Table cell style missing')
    if (status !== 'match')
      details[id] = { errors: errors.map((e) => e.message), difference: diff(ref, java) }
    rows.push([...row, status])
  }
  write(resolve(root, 'details' + v + '.json'), JSON.stringify(details, null, 2))
  console.log(
    v,
    Object.entries(
      Object.groupBy(
        rows.filter((r) => r[0] === v),
        (r) => r.at(-1),
      ),
    ).map(([k, v]) => [k, v.length]),
  )
}
const csv =
  rows
    .map((row) =>
      row
        .map(
          (x) =>
            '"' +
            (x && typeof x === 'object' ? JSON.stringify(x) : String(x ?? '')).replaceAll('"', '""') +
            '"',
        )
        .join(','),
    )
    .join('\n') + '\n'
write(resolve(root, 'matrix.csv'), csv)
if (csv !== readFileSync('matrix.csv', 'utf8'))
  throw Error('Component matrix changed. Review target/compatibility/matrix/matrix.csv and details*.json.')
