import assert from 'node:assert/strict'
import test from 'node:test'
import { normalize } from './shared.mjs'

for (const version of [4, 5]) {
  test(`v${version} preserves navbar and carousel ID relationships`, () => {
    const compare = (s) => normalize(s, version)
    const menu = '<input id="navbar-1"><label for="navbar-1">'
    assert.equal(compare(menu), compare(menu.replaceAll('navbar-1', '0123456789abcdef')))
    assert.notEqual(compare(menu), compare(menu.replace('for="navbar-1', 'for="navbar-2')))
    const slide = '<input name="mj-carousel-radio-carousel-0" id="mj-carousel-carousel-0-radio-1">'
    assert.equal(compare(slide), compare(slide.replaceAll('carousel-0', '0123456789abcdef')))
    assert.notEqual(compare(slide), compare(slide.replace('radio-carousel-0', 'radio-carousel-1')))
  })
}
test('v5 keeps the descendant combinator before a pseudo-class', () => {
  const css = '<style>.mj-carousel-thumbnail:hover { color: red; }</style>'
  assert.notEqual(normalize(css, 5), normalize(css.replace(':hover', ' :hover'), 5))
  assert.equal(normalize(css, 5), normalize('<style>.mj-carousel-thumbnail:hover{color:red;}</style>', 5))
})
