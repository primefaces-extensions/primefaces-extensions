---
name: updating-third-party-libraries
description: Use when adding, upgrading, patching or removing a third-party JavaScript/CSS library shipped by PrimeFaces Extensions (a file copied into core/src/main/resources/META-INF/resources/primefaces-extensions, an npm project under core/src/*, or monaco-editor), or when the build fails with "[SBOM] ... is out of date", "neither vendored nor first party", "matches no file" or "not in the esbuild meta file".
---

# Updating third-party JavaScript/CSS libraries

## Overview

The jars ship a CycloneDX SBOM of their third-party JavaScript/CSS, built by `src/sbom/sbom.mjs` during `generate-resources`:

| Jar | SBOM | Config |
|---|---|---|
| `primefaces-extensions` | `META-INF/sbom/primefaces-extensions-frontend.cdx.json` | `core/src/sbom/sbom.json` |
| `resources-monacoeditor` | `META-INF/sbom/resources-monacoeditor-frontend.cdx.json` | `monacoeditor/src/sbom/sbom.json` |

cyclonedx-maven-plugin writes the Maven SBOM (`target/bom.json`) of the Java dependencies in `prepare-package`; the
`sbom-merge` execution then adds the frontend components to it in `package`, so the SBOM deployed to Maven Central
(classifier `cyclonedx`, JSON only) lists both. Applications (for example Quarkus) merge the jar files into their own
SBOM, and scanners use them to report CVEs. A wrong version in `sbom.json` causes missed CVEs or
false alarms, so **never guess a version**: read it from the file banner, the npm package or the upstream tag. If it can't
be found, set `"version": null` and say so in `notes`.

Libraries arrive in one of two ways:

1. **npm projects** (`core/src/keynote`, `markdowneditor`, `orgchart`, `suneditor`, `whiteboard`, `monacoeditor/src/main/js`). Versions come
   from `package-lock.json` automatically. The `bundles` list names the packages that are shipped. Their transitive dependencies are
   added, minus optional dependencies. Whiteboard uses its esbuild metafile (`core/target/sbom/whiteboard.metafile.json`), so
   only the packages that are really bundled get listed.
2. **Hand-copied files** under `core/src/main/resources/META-INF/resources/primefaces-extensions/<folder>/`. Each one must be listed
   in the `vendored` array of `core/src/sbom/sbom.json`.

The build fails when a `.js`/`.css` file in the resource folder is neither in `vendored` nor in `firstParty`, or when a
`vendored` glob matches no file. Nothing can go stale without the build noticing.

## Upgrading a hand-copied library

1. Replace the file(s) and keep the names, including the numeric prefix (`0-` vendor, `1-` widget). The optimizer
   concatenates files in name order.
2. Reapply PrimeFaces Extensions patches. Look for `changes.txt`, `readme.txt` or `notes` in its `sbom.json` entry
   (timepicker, qtip2, waypoints, card, clockpicker).
3. In `core/src/sbom/sbom.json`, update `version` **and** the version inside `purl` (`pkg:npm/leaflet@1.9.4`). If the library
   bundles others (Handsontable bundles moment, numbro and pikaday, marked `"shared": true`), update those too.
4. PDF.js has its own recipe (`.claude/skills/upgrading-pdfjs`). After it runs, update the `pdfjs-dist` entry.

## Adding a hand-copied library

1. Copy it into the component folder as `0-<lib>.js` / `0-<lib>.css`. If the folder is new, add it to the optimizer `resourcesSet`
   includes in `core/pom.xml`.
2. Add a `vendored` entry:
   ```json
   { "name": "medium-zoom", "version": "1.0.6", "purl": "pkg:npm/medium-zoom@1.0.6", "license": "MIT",
     "url": "https://github.com/francoischalifour/medium-zoom", "files": ["imagezoom/0-medium-zoom.js"] }
   ```
   - `purl`: use `pkg:npm/<name>@<version>` when the code is published on npm. Scope `@` is written `%40`, and `group` holds the
     scope. Otherwise use `pkg:github/<owner>/<repo>@<tag>`, lowercase. Leave out `@version` when the version is unknown.
   - `license`: an SPDX id or expression (`MIT OR GPL-2.0-only`), read from the file header or upstream LICENSE.
   - `files`: globs relative to the resource folder (`*`, `**`, `?`). Include its CSS, images and license file.
3. Your own widget files must match a `firstParty` glob. `*/*-widget.js` and `*/*-widget.css` already do. Otherwise add the path.

## npm projects

- **Upgrade:** bump `package.json`, then run `npm install` in that folder to update `package-lock.json`. Nothing to change in `sbom.json`.
- **New shipped package:** add it to `bundles` of its project. A new npm project gets a new `npmProjects` entry. For an esbuild
  build, write `metafile: true` output outside the shipped folder and set `metafile`, as whiteboard does.
- **No `license` in package.json:** add `licenseOverrides: { "<name>": "<SPDX>" }` after you read the package's license file.

## Removing a library

Delete its files and its `vendored` entry. Remove it from `bundles` or `package.json` for npm projects.

## Verify

```sh
target/node/node src/sbom/sbom.mjs --config core/src/sbom/sbom.json --version test --out /tmp/x.cdx.json
mvn -pl core package -DskipTests   # the jar must contain META-INF/sbom/primefaces-extensions-frontend.cdx.json
```

Run whiteboard's `npm run build` first, or the metafile is missing. Check that the entry you changed shows the new version
and license in the output.
