# MJML release checks

Run these checks from the repository root on Linux with a JDK, Maven, Node 24, npm and curl.
The weekly and manual **MJML parity** workflow runs the same checks. The regular Maven build
does not install Node dependencies.

```sh
scripts/check-mjml-parity.sh
mvn -B -ntp verify
cd scripts/compatibility
npm ci --ignore-scripts --no-audit --no-fund
npx --no-install playwright install chromium --only-shell
npm run check
```

On a fresh Linux runner, use `--with-deps` for Playwright. To use an installed Chrome instead,
skip the browser install and run `CHROME_CHANNEL=chrome npm run check`.
The screenshot run uses four workers by default. Set `VISUAL_WORKERS` to adjust concurrency.

Reports go under `target/compatibility` at the repository root. Run `node run.mjs` before
`node baseline.mjs` or `node visual.mjs` to refresh their inputs. Run `mvn verify` again after
Java changes. The baseline check needs all three JARs and the Spring Surefire XML classpath.

## What the checks cover

1. `run.mjs` compares 512 unique generated templates and every checked-in golden input with
   MJML 4.18.0 and 5.4.1. Java uses explicit V4 and the default configuration for V5.
   The v4 reference uses the CLI formatter. The comparison normalizes whitespace and generated
   interactive IDs, plus CSS spacing and line breaks for v5. It separately compares Outlook
   conditional blocks and VML. The only permitted official warnings are direction on the RTL
   fixture and percentage border radii on the v4 social fixture. Inspect `corpus/diff*.json`,
   `warnings*.json`, `outlook*.json` and the paired HTML files for failures.
2. `matrix.mjs` reads the official component registries and validator dependencies and
   inspects the Java factories in a separate JVM. [matrix.csv](matrix.csv) records declared
   defaults and a rendered example for every component, allowed attribute and child rule.
   A wildcard uses a representative `mj-text`. Some probes add a control template, such as
   a background URL for a position override. Defaults can come from inheritance, the rendering
   code or the registry. The declared values alone do not determine HTML equivalence.
3. `parser.mjs` compares [32 cases per version](parser.json) against soft and strict validation.
   Inspect `parser/details.json` for diagnostics and the first HTML difference.
4. `baseline.mjs` checks V4 against the published 1.0.6 core JAR. It verifies SHA-256 digests
   for the three Maven Central artifacts and japicmp 0.28.0. See `baseline.json` and
   `*-api.txt` for HTML changes and source and binary compatibility. Inter-tag whitespace
   is reported separately. Changes in the accordion, carousel, hero and navbar families
   require a previous mismatch and a new match against official v4.
5. `visual.mjs` compares full-page screenshots at 375 and 1024 CSS pixels with no pixel
   tolerance. It blocks external requests, substitutes one local raster image, disables
   JavaScript and uses local fonts. Failures save both images and a pixel diff beside
   `screenshots/summary.json`. Chromium covers initial layout. Outlook markup checks do
   not exercise a live email client or interactive controls.

## How to interpret the snapshots

Both snapshots fail on changed outcomes, including improvements. Inspect the generated inputs
and output before updating a checked-in expectation. Keep the golden files independent.

For each official version, all 31 component examples match. The matrix covers 390 attributes
in v4 and 394 in v5, 58 child rules and an additional nested background case. Fourteen
attribute probes per version produce no observable change in the reference. Those are
inconclusive. Extra defaults are metadata only. Eight probes per version differ.

- Plain text inside `mj-raw` has an extra trailing space upstream under body, group, navbar,
  section, social and wrapper. The check verifies the rest of each document matches.
- Java moves `mj-raw position="file-start"` inside a column before the doctype. Upstream
  keeps that content in the body.
- For `mj-style inline="inline"` targeting table cells, Juice prepends declarations and
  can add HTML alignment attributes. Java appends declarations and can omit those attributes.

The parser cases distinguish the following behaviors.

- Java accepts a head-only document. The official renderers require a body.
  Java rejects the unclosed elements, unquoted attribute and duplicate attribute in these
  cases, while upstream repairs them.
- Unknown components, invalid attributes, invalid values or units and invalid nesting
  can produce matching HTML with different diagnostics. Java lacks the corresponding
  official soft warnings and strict rejections.
- Java throws `MjmlIncludeException` for the missing file. Official v4 warns in soft mode
  and rejects in strict mode. Official v5 accepts this example in both modes.
- Java decodes `&amp;` in the link example while upstream preserves the encoded form.
  The four matching CSS selectors produce different declaration order. The check verifies
  the expected declaration on the intended element in both outputs.
