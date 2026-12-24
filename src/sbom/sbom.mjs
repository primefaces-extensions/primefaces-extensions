/*
 * Writes a CycloneDX SBOM of the third-party JavaScript/CSS code shipped in META-INF/resources of a PrimeFaces
 * Extensions jar. The Maven SBOM (cyclonedx-maven-plugin) only lists the Java dependencies, these libraries are
 * invisible to it. Tools that build the SBOM of an application (e.g. Quarkus) can add the components of this file.
 *
 * Same idea as primefaces/primefaces#15695, which ships META-INF/sbom/primefaces-frontend.cdx.json.
 *
 * Usage: node sbom.mjs --config <module>/src/sbom/sbom.json --version <maven version> --out <file>
 *        node sbom.mjs --merge <frontend.cdx.json> --into <module>/target/bom.json
 *
 * The second form adds the components of a frontend SBOM to the Maven SBOM that cyclonedx-maven-plugin wrote, so
 * the SBOM deployed to Maven Central (classifier "cyclonedx") lists the JavaScript/CSS libraries too. Both files
 * must have the same root component (bom-ref); its dependencies are joined.
 *
 * The config (paths are relative to the config file) has:
 * - component: { group, name } of the Maven artifact, the root of the dependency graph.
 * - npmProjects: [{ dir, bundles }]: npm projects whose packages are copied or bundled into the jar. "bundles" names
 *   the packages that are shipped; they and their transitive dependencies (from package-lock.json) are listed.
 *   Build tooling in "dependencies" (e.g. cross-spawn) is thereby left out.
 * - resourceRoot: folder of the hand-copied resources, checked against "vendored" and "firstParty".
 * - firstParty: globs of PrimeFaces Extensions' own files.
 * - ignore: globs of files that are not shipped or not code.
 * - licenseOverrides: { "<npm name>": "<SPDX>" } for npm packages that do not declare their license in package.json.
 * - vendored: third-party code copied into resourceRoot by hand: { name, group, version, purl, license, url, files,
 *   notes, shared }. "version" is null when unknown. "shared": true for a library bundled inside a file of another
 *   vendored entry (e.g. moment in the Handsontable full build).
 *
 * The build fails if a vendored glob matches no file, or if a .js/.css file under resourceRoot is neither vendored,
 * first party nor ignored: a library added by hand must be added to the config, so the SBOM cannot silently go stale.
 *
 * No timestamp or serial number: the file is the same for the same sources (reproducible builds).
 * Plain Node, no dependencies: it runs with the Node that frontend-maven-plugin installs.
 */

import * as fs from "node:fs";
import * as path from "node:path";

/** @type {Record<string, string>} */
let licenseOverrides = {};

try {
    main();
} catch (e) {
    console.error(`[SBOM] ${e.message}`);
    process.exit(1);
}

function main() {
    const args = parseArgs(process.argv.slice(2));
    if (args.merge) {
        merge(path.resolve(args.merge), path.resolve(required(args, "into")));
        return;
    }
    const configPath = path.resolve(required(args, "config"));
    const outPath = path.resolve(required(args, "out"));
    const version = required(args, "version");
    const configDir = path.dirname(configPath);
    const config = JSON.parse(fs.readFileSync(configPath, "utf8"));
    licenseOverrides = config.licenseOverrides ?? {};

    const rootRef = `pkg:maven/${config.component.group}/${config.component.name}@${version}?type=jar`;

    /** @type {Map<string, object>} bom-ref -> component */
    const components = new Map();
    /** @type {Map<string, Set<string>>} bom-ref -> bom-refs it depends on */
    const dependencies = new Map([[rootRef, new Set()]]);

    for (const project of config.npmProjects ?? []) {
        const metafile = project.metafile ? path.resolve(configDir, project.metafile) : undefined;
        addNpmProject(path.resolve(configDir, project.dir), project.bundles, metafile, rootRef, components, dependencies);
    }

    if (config.resourceRoot) {
        const vendored = checkResources(path.resolve(configDir, config.resourceRoot), config);
        for (const entry of vendored) {
            const component = vendoredComponent(entry);
            if (components.has(component["bom-ref"])) {
                throw new Error(`Duplicate component <${component["bom-ref"]}> in <${configPath}>`);
            }
            components.set(component["bom-ref"], component);
            dependencies.set(component["bom-ref"], new Set());
            dependencies.get(rootRef).add(component["bom-ref"]);
        }
    }

    const sortedComponents = [...components.values()].sort((a, b) => compare(a["bom-ref"], b["bom-ref"]));
    const sortedDependencies = [...dependencies.entries()]
        .map(([ref, dependsOn]) => ({ ref, dependsOn: [...dependsOn].sort(compare) }))
        .sort((a, b) => (a.ref === rootRef ? -1 : b.ref === rootRef ? 1 : compare(a.ref, b.ref)));

    const sbom = {
        bomFormat: "CycloneDX",
        specVersion: "1.6",
        version: 1,
        metadata: {
            component: {
                type: "library",
                "bom-ref": rootRef,
                group: config.component.group,
                name: config.component.name,
                version,
                purl: rootRef,
            },
            properties: [{ name: "primefaces-extensions:sbom:scope", value: "Third-party code shipped in META-INF/resources" }],
        },
        components: sortedComponents,
        dependencies: sortedDependencies,
    };

    fs.mkdirSync(path.dirname(outPath), { recursive: true });
    fs.writeFileSync(outPath, JSON.stringify(sbom, null, 2) + "\n", "utf8");
    console.log(`SBOM with ${sortedComponents.length} components written to <${outPath}>`);
}

/**
 * Adds the components and dependencies of the frontend SBOM to the Maven SBOM, in place. Components already in the
 * Maven SBOM (same bom-ref) are kept as they are.
 */
function merge(frontendPath, mavenPath) {
    if (!fs.existsSync(mavenPath)) {
        throw new Error(`Maven SBOM <${mavenPath}> not found: cyclonedx-maven-plugin must run before the merge`);
    }
    const frontend = JSON.parse(fs.readFileSync(frontendPath, "utf8"));
    const maven = JSON.parse(fs.readFileSync(mavenPath, "utf8"));
    const rootRef = maven.metadata?.component?.["bom-ref"];
    if (rootRef !== frontend.metadata?.component?.["bom-ref"]) {
        throw new Error(`Root component <${frontend.metadata?.component?.["bom-ref"]}> of <${frontendPath}> is not <${rootRef}> of <${mavenPath}>`);
    }
    if (maven.specVersion !== frontend.specVersion) {
        throw new Error(`CycloneDX ${frontend.specVersion} of <${frontendPath}> does not match ${maven.specVersion} of <${mavenPath}>`);
    }

    maven.components = maven.components ?? [];
    const refs = new Set(maven.components.map(component => component["bom-ref"]));
    let added = 0;
    for (const component of frontend.components ?? []) {
        if (!refs.has(component["bom-ref"])) {
            refs.add(component["bom-ref"]);
            maven.components.push(component);
            added++;
        }
    }

    maven.dependencies = maven.dependencies ?? [];
    /** @type {Map<string, {ref: string, dependsOn?: string[]}>} */
    const dependencies = new Map(maven.dependencies.map(dependency => [dependency.ref, dependency]));
    for (const dependency of frontend.dependencies ?? []) {
        const existing = dependencies.get(dependency.ref);
        if (existing) {
            existing.dependsOn = [...new Set([...(existing.dependsOn ?? []), ...(dependency.dependsOn ?? [])])];
        } else {
            dependencies.set(dependency.ref, dependency);
            maven.dependencies.push(dependency);
        }
    }

    fs.writeFileSync(mavenPath, JSON.stringify(maven, null, 2) + "\n", "utf8");
    console.log(`SBOM <${mavenPath}>: ${added} components merged from <${frontendPath}>`);
}

/**
 * Adds the packages listed in "bundles" and their transitive dependencies, read from package-lock.json (v2/v3).
 * Optional dependencies and optional peers are left out: prebuilt dist files do not include them.
 * With an esbuild meta file, only the packages esbuild really bundled are listed: package.json dependencies often
 * include build tooling (e.g. sass in @excalidraw/excalidraw).
 */
function addNpmProject(dir, bundles, metafilePath, rootRef, components, dependencies) {
    const lockPath = path.join(dir, "package-lock.json");
    const lock = JSON.parse(fs.readFileSync(lockPath, "utf8"));
    const packages = lock.packages;
    if (!packages) {
        throw new Error(`<${lockPath}> has no "packages", lockfileVersion 2 or later is required`);
    }

    /** Resolves a dependency the way Node does: node_modules of the package, then of each parent folder. */
    const resolve = (fromLocation, name) => {
        let base = fromLocation;
        for (;;) {
            const candidate = base === "" ? `node_modules/${name}` : `${base}/node_modules/${name}`;
            if (packages[candidate]) {
                return candidate;
            }
            if (base === "") {
                return undefined;
            }
            const index = base.lastIndexOf("/node_modules/");
            base = index < 0 ? "" : base.substring(0, index);
        }
    };

    const bundled = metafilePath ? bundledLocations(metafilePath, dir, packages) : undefined;

    const refByLocation = new Map();
    const visit = location => {
        if (refByLocation.has(location)) {
            return refByLocation.get(location);
        }
        const entry = packages[location];
        const name = entry.name ?? location.substring(location.lastIndexOf("node_modules/") + "node_modules/".length);
        const ref = npmPurl(name, entry.version);
        refByLocation.set(location, ref);
        if (!components.has(ref)) {
            components.set(ref, npmComponent(name, entry, path.join(dir, location)));
        }
        const dependsOn = dependencies.get(ref) ?? new Set();
        dependencies.set(ref, dependsOn);
        const optionalPeers = entry.peerDependenciesMeta ?? {};
        const optional = new Set(Object.keys(entry.optionalDependencies ?? {}));
        const required = Object.keys(entry.dependencies ?? {}).filter(name => !optional.has(name));
        const peers = Object.keys(entry.peerDependencies ?? {}).filter(name => !optionalPeers[name]?.optional);
        for (const dependency of [...required, ...peers]) {
            if (dependency.startsWith("@types/")) {
                continue;
            }
            const resolved = resolve(location, dependency);
            if (resolved === undefined) {
                throw new Error(`Dependency <${dependency}> of <${location}> not found in <${lockPath}>`);
            }
            if (bundled === undefined || bundled.has(resolved)) {
                dependsOn.add(visit(resolved));
            }
        }
        return ref;
    };

    for (const bundle of bundles) {
        const location = resolve("", bundle);
        if (location === undefined) {
            throw new Error(`Bundled package <${bundle}> not found in <${lockPath}>`);
        }
        if (bundled !== undefined && !bundled.has(location)) {
            throw new Error(`Package <${bundle}> is listed in "bundles" but not in the esbuild meta file <${metafilePath}>`);
        }
        dependencies.get(rootRef).add(visit(location));
    }
    // Bundled, but not reachable through the dependencies (e.g. imported by our own entry file)
    for (const location of bundled ?? []) {
        if (!refByLocation.has(location)) {
            dependencies.get(rootRef).add(visit(location));
        }
    }
}

/**
 * @returns {Set<string>} The package-lock locations (e.g. node_modules/a/node_modules/b) of the inputs of an esbuild
 * meta file.
 */
function bundledLocations(metafilePath, dir, packages) {
    if (!fs.existsSync(metafilePath)) {
        throw new Error(`esbuild meta file <${metafilePath}> not found, run the npm build of <${dir}> first`);
    }
    const metafile = JSON.parse(fs.readFileSync(metafilePath, "utf8"));
    const locations = new Set();
    for (const input of Object.keys(metafile.inputs)) {
        const normalized = input.replace(/\\/g, "/");
        const index = normalized.lastIndexOf("node_modules/");
        if (index < 0) {
            continue;
        }
        const rest = normalized.substring(index + "node_modules/".length).split("/");
        const name = rest[0].startsWith("@") ? `${rest[0]}/${rest[1]}` : rest[0];
        const location = normalized.substring(0, index) + "node_modules/" + name;
        if (!packages[location]) {
            throw new Error(`Bundled file <${input}> of <${metafilePath}> is in no package of the package-lock.json`);
        }
        locations.add(location);
    }
    return locations;
}

function npmComponent(name, entry, packageDir) {
    const slash = name.startsWith("@") ? name.indexOf("/") : -1;
    const ref = npmPurl(name, entry.version);
    const component = {
        type: "library",
        "bom-ref": ref,
        ...(slash > 0 ? { group: name.substring(0, slash) } : {}),
        name: slash > 0 ? name.substring(slash + 1) : name,
        version: entry.version,
        purl: ref,
    };
    const hash = sha512Hex(entry.integrity);
    if (hash) {
        component.hashes = [{ alg: "SHA-512", content: hash }];
    }
    const license = entry.license ?? readLicenseFromPackageJson(packageDir) ?? licenseOverrides[name];
    if (license) {
        component.licenses = cycloneDxLicenses(license);
    }
    if (entry.resolved) {
        component.externalReferences = [{ type: "distribution", url: entry.resolved }];
    }
    return component;
}

/**
 * Checks that every .js/.css file under the resource root is accounted for and returns the vendored entries with
 * their matched files.
 */
function checkResources(root, config) {
    const files = listFiles(root);
    const firstParty = (config.firstParty ?? []).map(globToRegExp);
    const ignore = (config.ignore ?? []).map(globToRegExp);
    const vendored = (config.vendored ?? []).map(entry => ({ ...entry, patterns: entry.files.map(globToRegExp), matched: [] }));
    const errors = [];

    for (const file of files) {
        if (ignore.some(re => re.test(file))) {
            continue;
        }
        const owners = vendored.filter(entry => entry.patterns.some(re => re.test(file)));
        const isFirstParty = firstParty.some(re => re.test(file));
        owners.forEach(entry => entry.matched.push(file));
        // "shared": a library bundled inside another vendored file, e.g. moment in the Handsontable full build
        if (owners.filter(entry => !entry.shared).length > 1) {
            errors.push(`<${file}> is claimed by several vendored components: ${owners.map(o => o.name).join(", ")}`);
        }
        if (owners.length > 0 && isFirstParty) {
            errors.push(`<${file}> is both vendored (${owners[0].name}) and first party`);
        }
        if (owners.length === 0 && !isFirstParty && /\.(js|mjs|css)$/.test(file)) {
            errors.push(`<${file}> is neither vendored nor first party: add it to "vendored" or "firstParty"`);
        }
    }
    for (const entry of vendored) {
        entry.patterns.forEach((re, i) => {
            if (!entry.matched.some(file => re.test(file))) {
                errors.push(`"${entry.files[i]}" of vendored component <${entry.name}> matches no file`);
            }
        });
    }
    if (errors.length > 0) {
        throw new Error(`SBOM config <${root}> is out of date:\n  ${errors.join("\n  ")}`);
    }
    return vendored;
}

function vendoredComponent(entry) {
    const component = {
        type: "library",
        "bom-ref": entry.purl,
        ...(entry.group ? { group: entry.group } : {}),
        name: entry.name,
        ...(entry.version ? { version: entry.version } : {}),
        purl: entry.purl,
        licenses: cycloneDxLicenses(entry.license),
        externalReferences: [{ type: "vcs", url: entry.url }],
    };
    const notes = [`Copied into the PrimeFaces Extensions sources: ${entry.files.join(", ")}`];
    if (entry.notes) {
        notes.push(entry.notes);
    }
    component.pedigree = { notes: notes.join(". ") };
    return component;
}

function listFiles(root) {
    const result = [];
    const walk = relative => {
        for (const dirent of fs.readdirSync(path.join(root, relative), { withFileTypes: true })) {
            const child = relative === "" ? dirent.name : `${relative}/${dirent.name}`;
            if (dirent.isDirectory()) {
                walk(child);
            } else {
                result.push(child);
            }
        }
    };
    walk("");
    return result.sort(compare);
}

/** Supports **, * and ?. */
function globToRegExp(glob) {
    let re = "";
    for (let i = 0; i < glob.length; i++) {
        const c = glob[i];
        if (c === "*" && glob[i + 1] === "*") {
            re += glob[i + 2] === "/" ? "(?:.*/)?" : ".*";
            i += glob[i + 2] === "/" ? 2 : 1;
        } else if (c === "*") {
            re += "[^/]*";
        } else if (c === "?") {
            re += "[^/]";
        } else {
            re += c.replace(/[.+^${}()|[\]\\]/g, "\\$&");
        }
    }
    return new RegExp(`^${re}$`);
}

function cycloneDxLicenses(license) {
    if (/^[A-Za-z0-9.+-]+$/.test(license)) {
        return [{ license: { id: license } }];
    }
    if (/\s(OR|AND|WITH)\s/.test(license)) {
        return [{ expression: license.replace(/^\((.*)\)$/, "$1") }];
    }
    return [{ license: { name: license } }];
}

function readLicenseFromPackageJson(packageDir) {
    const file = path.join(packageDir, "package.json");
    if (!fs.existsSync(file)) {
        return undefined;
    }
    const json = JSON.parse(fs.readFileSync(file, "utf8"));
    if (typeof json.license === "string") {
        return json.license;
    }
    if (typeof json.license?.type === "string") {
        return json.license.type;
    }
    if (Array.isArray(json.licenses)) {
        const types = json.licenses.map(l => (typeof l === "string" ? l : l?.type)).filter(t => typeof t === "string");
        return types.length > 0 ? types.join(" OR ") : undefined;
    }
    return undefined;
}

function sha512Hex(integrity) {
    const sri = (integrity ?? "").split(/\s+/).find(part => part.startsWith("sha512-"));
    return sri ? Buffer.from(sri.substring("sha512-".length), "base64").toString("hex") : undefined;
}

/** @returns The package URL, e.g. pkg:npm/%40excalidraw/excalidraw@0.18.1. */
function npmPurl(name, version) {
    return `pkg:npm/${name.split("/").map(encodeURIComponent).join("/")}@${encodeURIComponent(version)}`;
}

function compare(a, b) {
    return a < b ? -1 : a > b ? 1 : 0;
}

function parseArgs(argv) {
    const result = {};
    for (let i = 0; i < argv.length; i += 2) {
        if (!argv[i].startsWith("--")) {
            throw new Error(`Unexpected argument <${argv[i]}>`);
        }
        result[argv[i].substring(2)] = argv[i + 1];
    }
    return result;
}

function required(args, name) {
    if (!args[name]) {
        throw new Error(`Missing argument --${name}`);
    }
    return args[name];
}
