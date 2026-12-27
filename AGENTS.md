# AGENTS.md

This file provides guidance to AI coding agents (Claude Code, Codex, Cursor, Copilot, Gemini CLI, etc.) when working with code in this repository.

## Overview

PrimeFaces Extensions: extra JSF components on top of PrimeFaces. Master tracks **PrimeFaces 17.0.0-SNAPSHOT** (`primefaces.core.version` in the root `pom.xml`). Sources use `jakarta.*` and compile for Java 17. CI builds on JDK 17 and 25.

**PrimeFaces SNAPSHOT must exist in your local `~/.m2`.** CI clones `primefaces/primefaces` and runs `mvn -U install -Pquick` there before building this repo. If a build fails on missing `org.primefaces` classes or on the `primefaces-cdk-impl` processor, rebuild PrimeFaces the same way.

## Modules

- `core`: the `primefaces-extensions` jar, which holds all components, converters and client resources.
- `monacoeditor`: the `resources-monacoeditor` jar. A webpack build of monaco-editor (`src/main/js`). Its glue widget JS lives in `core` under `primefaces-extensions/monacoeditor`.
- `showcase`: the demo webapp (Jetty for dev, TomEE for the Docker deploy).
- `primefaces-extensions-selenium`: Selenium page-object components for PFE widgets (`primefaces-extensions-selenium-components`).
- `primefaces-extensions-integration-tests`: Selenium/JUnit 5 tests that run against XHTML pages in `src/main/webapp/<component>/`.

## Commands

```sh
mvn clean install -T1C                 # full build (this is what CI runs, plus -Pminify)
mvn clean install -Pminify             # minify/compress JS+CSS (default build aggregates without compressing)
mvn -pl core install -DskipTests       # rebuild core only (do this before running the showcase after core changes)
mvn -pl core test -Dtest=ClassNameTest            # single unit test class
mvn -pl core test -Dtest=ClassNameTest#method     # single test method
mvn spotless:apply                     # fix formatting/imports/license headers (spotless:check runs in validate)
```

The showcase runs at http://localhost:8080/showcase/:
```sh
cd showcase && mvn -Ddev               # jetty:run with MyFaces, Development stage
mvn -pl showcase process-classes       # check tags and EL expressions of the pages (primefaces-maven-plugin), errors fail the build
mvn -pl showcase test                  # page-convention/menu/example-coverage tests
bash showcase/src/test/scripts/crawl.sh   # with server running, expects "OK N/N"
```

Integration tests need Chrome or Firefox:
```sh
mvn -pl primefaces-extensions-integration-tests verify -P integration-tests,headless,chrome -Dspotless.check.skip=true -am
# add -Dit.test=ClockPicker001Test to run one class; other profiles: firefox, client-state-saving, theme-aura
```

The build runs a Node toolchain through `frontend-maven-plugin`, installed into `target/node`. `core` runs `npm ci` for Keynote (`core/src/keynote`, copied into `target/generated-sources/keynote`), MarkdownEditor (`core/src/markdowneditor`, copied into `target/generated-sources/markdowneditor`), SunEditor (`core/src/suneditor`, copied into `target/generated-sources/suneditor`), and OrgChart (`core/src/orgchart`, copied into `target/generated-sources/orgchart`), generates Monaco editor options, and type-checks the monaco widget JS with `tsc` during `verify`.

## Component architecture (core)

Each component lives in `core/src/main/java/org/primefaces/extensions/component/<name>/`. It follows the PrimeFaces CDK pattern:

- `XxxBase`: an abstract class annotated with `@FacesComponentBase`. It declares the attributes as abstract getters annotated with `@Property(description=..., defaultValue=...)`, plus the ajax events through `@FacesBehaviorEvents`. It defines `COMPONENT_TYPE`, `COMPONENT_FAMILY` and `DEFAULT_RENDERER`.
- The `primefaces-cdk-impl` annotation processor generates `XxxBaseImpl`, with the state-helper getters/setters and a `ClientBehaviorEventKeys` enum. **Do not hand-write attribute accessors.** Add an abstract `@Property` getter instead. Declare facets with `@Facet`, and closed value lists with `allowedValues`: the page check reports everything else.
- `Xxx extends XxxBaseImpl`: annotated with `@FacesComponent`, `@FacesComponentInfo` and `@ResourceDependency`. Holds the event queueing logic (`queueEvent`) and other behavior.
- `XxxRenderer extends CoreRenderer<Xxx>`: annotated with `@FacesRenderer` and `@FacesRendererInfo`. Renders the markup and the widget init script.
- **The taglib is generated** from these annotations during `process-classes` (`primefaces-extensions.taglib.xml`). The same CDK goal writes `primefaces-extensions.urn.taglib.xml` for the `primefaces.extensions` namespace (`shortUri`) and `primefaces-extensions.taglib.json`, which the page check reads. Do not hand-edit the taglib.

Client resources live in `core/src/main/resources/META-INF/resources/primefaces-extensions/<name>/`. `resources-optimizer-maven-plugin` (configured in `core/pom.xml`) aggregates each subdirectory into one `<name>/<name>.js` / `.css`, in filename order. That is why files carry numeric prefixes such as `0-counter.js` (vendor library) and `1-counter-widget.js` (PrimeFaces widget). Components reference the aggregated file, for example `@ResourceDependency(library = Constants.LIBRARY, name = "counter/counter.js")`. **A new resource folder must be added to the optimizer `resourcesSet` includes in `core/pom.xml`.** The jar plugin also excludes some source folders (`core/**` and others) because only their aggregated output ships.

**Third-party JS/CSS is listed in a shipped SBOM.** `src/sbom/sbom.mjs` writes `META-INF/sbom/*-frontend.cdx.json` (CycloneDX) into the `core` and `monacoeditor` jars. npm projects come from their `package-lock.json`. Files copied by hand into the resource folder must be listed in `core/src/sbom/sbom.json`, or the build fails. The same components are merged (`sbom.mjs --merge`) into each module's Maven SBOM `target/bom.json`, which is deployed to Maven Central with classifier `cyclonedx`. Follow `.claude/skills/updating-third-party-libraries/SKILL.md` when you add, upgrade or remove a library.

**DocumentViewer (PDF.js) is not hand-edited.** Upgrade it with the recipe in `.claude/skills/upgrading-pdfjs/SKILL.md`. Its script rebuilds `documentviewer/` from the upstream legacy dist and applies the PrimeFaces patches.

## Integration tests

Each test class extends `AbstractPrimeExtensionsPageTest`. A nested `Page extends AbstractPrimePage` holds `@FindBy` fields typed as PrimeFaces selenium components. Test methods take `Page page` as a parameter. Tests are named `<Component>NNNTest` and are paired with `src/main/webapp/<component>/<component>NNN.xhtml`.

## Code standards (from CONTRIBUTING.md and the build)

- Checkstyle (`src/conf/checkstyle.xml`) and Spotless both run in `validate` and fail the build. Spotless uses the Eclipse formatter `src/conf/eclipse-pfe-formatter.xml`, import order `java,jakarta,javax,org,com`, removes unused imports, and enforces the MIT license header (`src/conf/license.txt`).
- 4-space indent, max line length 160, LF line endings, ASCII-only `.java`, no compilation warnings.
- No autoboxing/unboxing. Use index loops instead of for-each over `ArrayList`s. Public API needs javadoc.
- XHTML: self-closing tags take a space before `/>`. Inline scripts go in a commented `<![CDATA[...]]>`.

## Releasing

Run the GitHub Actions "Release" workflow (`workflow_dispatch`), which takes the release version and the next SNAPSHOT version. It sets the versions in the poms, tags, and deploys to Maven Central.
