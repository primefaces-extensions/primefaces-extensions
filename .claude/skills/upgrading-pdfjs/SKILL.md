---
name: upgrading-pdfjs
description: Use when upgrading or patching PDF.js (Mozilla pdfjs-dist) behind the PrimeFaces Extensions DocumentViewer (pe:documentViewer), or when the viewer shows 404s for cmaps, standard_fonts, wasm, locale or worker files, "Invalid factory url", "file origin does not match viewer's", or a wrong toolbar language.
---

# Upgrading PDF.js for DocumentViewer

## Overview

DocumentViewer renders `documentviewer/pdfviewer.html` in an iframe, served as a JSF resource. JSF resource URLs look like
`.../jakarta.faces.resource/documentviewer/cmaps/X.bcmap.xhtml?ln=primefaces-extensions&v=...`, so stock PDF.js
(`${baseUrl}${filename}`) can't find anything. **Never hand-edit the bundled JS.** `scripts/upgrade-pdfjs.mjs` rebuilds the
whole folder from the upstream **legacy** dist and applies anchored patches. If an anchor moved, it stops and names the patch.

The patch convention: base URLs come from `window.pfeResource("<dir>/[filename]")`, which is defined in `pdfviewer.html` and
wraps `parent.PrimeFaces.resources.getFacesResource`. Every concatenation site becomes `base.replace("[filename]", file)`.

## File map (target: `core/src/main/resources/META-INF/resources/primefaces-extensions/documentviewer/`)

| Upstream (legacy dist) | Shipped as | Notes |
|---|---|---|
| `build/pdf.mjs` | `pdf.js` | loaded first, sets `globalThis.pdfjsLib` |
| `web/viewer.mjs` | `pdf.viewer.js` | AppOption defaults point at JSF resources |
| `build/pdf.worker.mjs`, `pdf.sandbox.mjs`, `pdf.renderer.mjs` | same name, `.js` | `.js` so containers serve `text/javascript` |
| `web/viewer.html` + `viewer.css` | `pdfviewer.html` | CSP meta removed, CSS inlined with images as data URIs, loader script added |
| `web/locale/<l>/viewer.ftl`, `locale.json` | `locale/<l>.locale.txt`, `locale/locales.txt` | plus an `en` copy of `en-US` |
| `web/cmaps, iccs, images, standard_fonts, wasm` | copied verbatim | |

## Steps

1. Get the versions: `gh release list -R mozilla/pdf.js -L 3`. For the current one, run `grep -m1 -o "pdfjsVersion = .*" pdf.js` in the target folder.
2. Download and extract into a fresh scratch dir:
   `curl -sSLO https://github.com/mozilla/pdf.js/releases/download/vX.Y.Z/pdfjs-X.Y.Z-legacy-dist.zip && unzip -q pdfjs-X.Y.Z-legacy-dist.zip -d legacy`
3. From the repo root, run `node .claude/skills/upgrading-pdfjs/scripts/upgrade-pdfjs.mjs <scratch>/legacy`. It wipes and rebuilds the target folder.
4. If it reports **FAILED patches**, find the same logic in the new upstream file (search for the option name, `wasmUrl`,
   `imageResourcesPath`, the error text, and so on). Update the `PATCHES` entry and rerun. A failed run leaves the folder half-patched,
   and each rerun rebuilds it from scratch. Treat **AUDIT** lines as possible new
   `${url}${file}` sites: patch them the same way. A new upstream file or option that loads a resource needs a new patch too.
5. Syntax check: for each `pdf*.js`, copy it to a temp `x.mjs` and run `node --check x.mjs`.
6. Verify in the showcase (required):
   ```sh
   mvn -pl core install -DskipTests
   cd showcase && mvn -Ddev          # http://localhost:8080/showcase/ui/media/documentviewer
   ```
   Check all of these: the URL / Resource / StreamedContent tabs render; the Advanced example opens on page 2 and switching to
   German gives "von 12" in the toolbar; the Japanese PDF renders (cmaps); toolbar icons show. DevTools must show no 404s and no
   console errors.
   Headless option: in a scratch dir run `npm i puppeteer-core`, copy `scripts/check-showcase.mjs` into it, and run
   `node check-showcase.mjs <url> <shotDir>` (set `CHROME` to the browser path if needed). Every iframe needs `pages` > 0,
   and the `de` line must show `von`. Then read the screenshots.
7. Update `version` and `purl` of the `pdfjs-dist` entry in `core/src/sbom/sbom.json` (the SBOM shipped in the jar).
8. Update the version in the PR title or changelog. Git's LF/CRLF warnings on the SVGs are harmless.

## Common mistakes

- Using the modern dist instead of `-legacy-dist`. Older browsers break (see the FF 113 history).
- Concatenating `pdf.mjs` and `viewer.mjs` into one file. This was the pre-6.x approach. It needs duplicate webpack-runtime and
  `const` removal hacks. Keep the two files separate.
- Forcing one font (old LiberationSans hack for #1864). The real cause was the worker's `url(${localFontPath}${path})`, which is now patched.
- Using the deprecated `PrimeFaces.getFacesResource`. Use `PrimeFaces.resources.getFacesResource`, via `pfeResource`.
