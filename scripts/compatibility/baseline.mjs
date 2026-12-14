import { createHash } from 'node:crypto'
import { execFileSync } from 'node:child_process'
import { existsSync, readFileSync, readdirSync, mkdirSync } from 'node:fs'
import { resolve } from 'node:path'
import { base, workspace, write, normalize } from './shared.mjs'
const { root, render, output } = workspace('corpus')

const modules = ['core', 'resolvers', 'spring']
const digests = {
  core: 'f6fa0b774f966876d8ad51bf06cd2437990db9774488c7f9e1753856142ca647',
  resolvers: 'c690e2c2ba28556ed7294b62bd4116196cf27d5a992371a0090fc3a04a913f61',
  spring: 'b8395dbb4e73e8d3a3b04ef5c5fb37c2747405acd6533a2d528c135acd5c465a',
  japicmp: '4ec8f0396eaf6669bbbcb0418e17862ef29e81c0f174c5f59ecd11a887988f19',
}
const artifacts = resolve(base, 'artifacts')
mkdirSync(artifacts, { recursive: true })
const previous = (m) => resolve(artifacts, m + '.jar')
const version = readFileSync('../../pom.xml', 'utf8').match(/<version>([^<]+)<\/version>/)[1]
const current = (m) => resolve('../../mjml-java-' + m + '/target/mjml-java-' + m + '-' + version + '.jar')
for (const [name, hash] of Object.entries(digests)) {
  const path = previous(name)
  const url =
    name === 'japicmp'
      ? 'com/github/siom79/japicmp/japicmp/0.28.0/japicmp-0.28.0-jar-with-dependencies.jar'
      : `dev/jcputney/mjml-java-${name}/1.0.6/mjml-java-${name}-1.0.6.jar`
  if (!existsSync(path))
    execFileSync('curl', ['-fsSL', '--retry', '3', '-o', path, 'https://repo.maven.apache.org/maven2/' + url])
  if (createHash('sha256').update(readFileSync(path)).digest('hex') !== hash)
    throw Error('Checksum mismatch: ' + name)
}
render('published', previous('core'))
const report = {}
const files = readdirSync(resolve(root, 'inputs')).filter((n) => n.endsWith('.mjml'))
if (files.length < 556) throw Error('Run the full corpus first')
for (const file of files) {
  const id = file.slice(0, -5)
  const old = output('published', id),
    now = output('java4', id)
  if (old === now) continue
  if (old.replace(/>\s+</g, '><') === now.replace(/>\s+</g, '><')) {
    report[id] = 'inter-tag whitespace'
    continue
  }
  // Only the four independently verified fixes may change normalized V4 output.
  // Require exact agreement with the official renderer for every changed example.
  const approved = /^(accordion|navbar|hero|carousel)-\d\d$/.test(id)
  const ref = normalize(output('official4', id), 4)
  if (!approved || normalize(now, 4) !== ref || normalize(old, 4) === ref) {
    console.error('Unreviewed 1.0.6 change:', id)
    process.exitCode = 1
  }
  report[id] = 'changed'
}
write(resolve(base, 'baseline.json'), JSON.stringify(report, null, 2))
console.log(
  '1.0.6',
  files.length - Object.keys(report).length,
  'byte-identical,',
  Object.values(report).filter((x) => x === 'inter-tag whitespace').length,
  'spacing only,',
  Object.values(report).filter((x) => x === 'changed').length,
  'changed',
)

// Use external libraries from the actual Maven test runtime. Keep project JARs
// separate so each side resolves the matching core and resolver interfaces.
const reports = resolve('../../mjml-java-spring/target/surefire-reports')
const xml = readFileSync(
  resolve(
    reports,
    readdirSync(reports).find((n) => n.startsWith('TEST-') && n.endsWith('.xml')),
  ),
  'utf8',
)
const deps = xml
  .match(/name="java.class.path" value="([^"]+)"/)[1]
  .split(':')
  .filter((p) => p.endsWith('.jar') && !p.includes('/target/'))
for (const mod of modules) {
  const cp = (jar) => [...deps, ...modules.filter((m) => m !== mod).map(jar)].join(':')
  const args = [
    '-jar',
    previous('japicmp'),
    '-o',
    previous(mod),
    '-n',
    current(mod),
    '--old-classpath',
    cp(previous),
    '--new-classpath',
    cp(current),
    '--only-modified',
    '--error-on-binary-incompatibility',
    '--error-on-source-incompatibility',
  ]
  try {
    const result = execFileSync('java', args, { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] })
    write(resolve(base, mod + '-api.txt'), result)
    console.log(mod, 'source and binary API checks passed')
  } catch (err) {
    write(resolve(base, mod + '-api.txt'), err.stdout + '\n' + err.stderr)
    console.error(mod, 'API check failed', err.stderr.slice(0, 300))
    process.exitCode = 1
  }
}
