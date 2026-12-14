// Five independent switches per family, with stable IDs for reproducing a failure.
export function generated() {
  const cases = new Map()
  for (let i = 0; i < 32; i++) {
    const flag = (bit) => Boolean(i & (1 << bit))
    const option = (bit, yes, no = '') => (flag(bit) ? yes : no)
    const align = option(0, 'right', 'left')
    const pad = option(1, '8px 16px', '0px')
    const color = option(2, '#336699', '#222222')
    const width = option(3, '540px', '600px')
    const dir = option(4, 'rtl', 'ltr')
    const section = (content) =>
      `<mj-section direction="${dir}"><mj-column>${content}</mj-column></mj-section>`
    const add = (family, body, head = '') => {
      const input = `<mjml lang="en" dir="${dir}"><mj-head>${head}</mj-head><mj-body width="${width}">${body}</mj-body></mjml>`
      cases.set(`${family}-${String(i).padStart(2, '0')}`, input)
    }
    const common = `align="${align}" padding="${pad}"`
    const text = `<mj-text ${common} color="${color}">Price &amp; <b>delivery</b></mj-text>`
    const cols = `<mj-column>${text}</mj-column><mj-column><mj-text>Second column</mj-text></mj-column>`
    add('text', section(text), '<mj-title>Order</mj-title><mj-preview>View order</mj-preview>')
    add(
      'button',
      section(
        `<mj-button ${common} background-color="${color}" href="https://example.org/order">Open order</mj-button>`,
      ),
    )
    add(
      'image',
      section(
        `<mj-image ${common} width="${option(2, '128px', '220px')}" alt="Example" src="https://example.org/image.png" />`,
      ),
    )
    add(
      'table',
      section(
        `<mj-table ${common} color="${color}" cellspacing="2"><tr><td>One</td><td>Two</td></tr></mj-table>`,
      ),
    )
    add(
      'divider',
      section(`<mj-divider ${common} border-color="${color}" width="75%"/><mj-spacer height="16px"/>`),
    )
    add('group', `<mj-section><mj-group direction="${dir}">${cols}</mj-group></mj-section>`)
    add('columns', `<mj-section direction="${dir}" padding="${pad}">${cols}</mj-section>`)
    add(
      'wrapper',
      `<mj-wrapper background-color="${color}" padding="${pad}">${section(text)}${section('<mj-spacer height="10px"/>')}</mj-wrapper>`,
    )
    add(
      'attributes',
      section(`<mj-text mj-class="brand" align="${align}">Class</mj-text>`),
      `<mj-attributes><mj-all font-family="Arial"/><mj-text padding="${pad}"/><mj-class name="brand" color="${color}"/></mj-attributes>`,
    )
    add(
      'social',
      section(
        `<mj-social mode="${option(0, 'vertical', 'horizontal')}" padding="${pad}" icon-size="${option(2, '24px', '36px')}"><mj-social-element name="facebook" href="https://example.org">Follow</mj-social-element></mj-social>`,
      ),
    )
    add(
      'hero',
      `<mj-hero mode="fixed-height" height="240px" padding="${pad}" background-color="${color}" vertical-align="${option(0, 'middle', 'top')}">${text}</mj-hero>`,
    )
    add(
      'accordion',
      section(
        `<mj-accordion icon-position="${align}" padding="${pad}"><mj-accordion-element><mj-accordion-title color="${color}">Question</mj-accordion-title><mj-accordion-text>Answer</mj-accordion-text></mj-accordion-element></mj-accordion>`,
      ),
    )
    add(
      'navbar',
      section(
        `<mj-navbar hamburger="hamburger" align="${align}" ico-padding="${pad}"><mj-navbar-link href="https://example.org" color="${color}">Home</mj-navbar-link></mj-navbar>`,
      ),
    )
    add(
      'carousel',
      section(
        `<mj-carousel align="${align}" padding="${pad}" tb-selected-border-color="${color}"><mj-carousel-image src="https://example.org/a.png"/><mj-carousel-image src="https://example.org/b.png"/></mj-carousel>`,
      ),
    )
    add('raw', section(`<mj-raw><!-- literal --></mj-raw>${text}`))
    add(
      'nested',
      `<mj-section background-color="${color}"><mj-column padding="${pad}" inner-background-color="#ffffff"><mj-text align="${align}">Nested</mj-text></mj-column></mj-section>`,
    )
  }
  if (new Set(cases.values()).size !== 512) throw Error('Duplicate or missing generated template')
  return cases
}
