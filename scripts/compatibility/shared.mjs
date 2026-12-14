import { execFileSync } from 'node:child_process'
import { mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'

export const base = resolve('../../target/compatibility')
const core = resolve('../../mjml-java-core/target/classes')

const read = (path) => readFileSync(path, 'utf8')
const write = (path, data) => writeFileSync(path, data)
function normalize(s, version) {
  // Give each generated token one stable alias across selectors, controls and labels.
  const ids = new Map()
  const generated = /(?<=(?:id|for)=")(?:[0-9a-f]{16}|navbar-\d+)(?=")|(?<=mj-carousel-(?:radio-)?)(?:[0-9a-f]{16}|carousel-\d+)(?=[-" .{+:)\n]|$)/g
  s = s
    .replace(/\r\n?/g, '\n')
    .replace(/[ \t]+/g, ' ')
    .replace(/ *\n */g, '\n')
    .replace(/\n{2,}/g, '\n')
    .replace(/>\s+</g, '><')
    .replace(/\s+>/g, '>')
    .replace(generated, (token) => {
      if (!ids.has(token)) ids.set(token, 'ID' + ids.size)
      return ids.get(token)
    })
    .trim()
  if (version === 5)
    s = s
      .replace(/<style\b.*?<\/style>/gs, (css) => css.replace(/\s*([{};,>+!~])\s*/g, '$1').replace(/:\s+/g, ':'))
      .replaceAll('\n', ' ')
  return s
}
function diff(a, b) {
  if (a === b) return null
  let i = 0
  while (a[i] === b[i]) i++
  return [a, b].map((s) => s.slice(Math.max(i - 20, 0), i + 90))
}
export function workspace(name) {
  const root = resolve(base, name)
  mkdirSync(root, { recursive: true })
  function reset(name) {
    const dir = resolve(root, name)
    rmSync(dir, { recursive: true, force: true })
    mkdirSync(dir, { recursive: true })
    return dir
  }

  execFileSync('javac', ['--release', '17', '-cp', core, '-d', root, 'Render.java', 'Registry.java'])
  function render(name, cp) {
    reset(name)
    execFileSync('java', ['-cp', root + ':' + cp, 'Render', root, name], {
      encoding: 'utf8',
      stdio: ['ignore', 'inherit', 'pipe'],
    })
  }
  function output(name, id) {
    return read(resolve(root, name, id + '.html'))
  }
  return { root, reset, render, output }
}
export { core, read, write, normalize, diff }
