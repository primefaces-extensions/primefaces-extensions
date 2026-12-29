'use strict';

const fs = require('fs');
const path = require('path');

const sourceDir = path.resolve(__dirname, '..', 'node_modules', 'reveal.js');
const outputDir = process.argv[2]
    ? path.resolve(process.argv[2])
    : path.resolve(__dirname, '..', '..', '..', 'target', 'generated-sources', 'keynote');

const distFiles = [
    ['dist/reveal.js', 'lib/reveal.js'],
    ['dist/reveal.css', 'lib/reveal.css'],
    ['dist/plugin/markdown.js', 'plugin/markdown/markdown.js']
];

function stripSourceMapComment(content, isCss) {
    if (isCss) {
        return content.replace(/\r?\n\/\*# sourceMappingURL=[^\r\n]*\*\/\r?\n?$/, '\n');
    }
    return content.replace(/\r?\n\/\/# sourceMappingURL=[^\r\n]*\r?\n?$/, '\n');
}

function copyFile(from, to, transform) {
    const source = path.join(sourceDir, from);
    if (!fs.existsSync(source)) {
        throw new Error(`Expected Reveal.js asset is missing: ${source}. The upstream package layout may have changed.`);
    }
    fs.mkdirSync(path.dirname(to), { recursive: true });
    if (transform) {
        const content = fs.readFileSync(source, 'utf8');
        fs.writeFileSync(to, transform(content), 'utf8');
    } else if (from.endsWith('.js')) {
        const content = fs.readFileSync(source, 'utf8');
        fs.writeFileSync(to, stripSourceMapComment(content, false), 'utf8');
    } else if (from.endsWith('.css')) {
        const content = fs.readFileSync(source, 'utf8');
        fs.writeFileSync(to, stripSourceMapComment(content, true), 'utf8');
    } else {
        fs.copyFileSync(source, to);
    }
}

const fontDataUriMap = new Map();
let replacedFontCount = 0;

function rewriteThemeUrls(content, themeFile) {
    return stripSourceMapComment(content, true).replace(
        /url\(\s*(['"]?)(data:font\/woff;base64,[A-Za-z0-9+/=]+)\1\s*\)/g,
        (_, _quote, dataUri) => {
            const resourceUrl = fontDataUriMap.get(dataUri);
            if (!resourceUrl) {
                throw new Error(`Unrecognized inlined font data URI in Reveal.js theme: ${themeFile}.`);
            }
            replacedFontCount++;
            return `url("${resourceUrl}")`;
        }
    );
}

function copyFontDir(fontDir, currentRelative = '') {
    const sourceSubDir = path.join(sourceDir, 'css', 'theme', 'fonts', fontDir, currentRelative);
    const entries = fs.readdirSync(sourceSubDir, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name));
    for (const entry of entries) {
        const rel = currentRelative ? path.join(currentRelative, entry.name) : entry.name;
        const from = path.join('css', 'theme', 'fonts', fontDir, rel);
        const to = path.join(outputDir, 'theme', 'fonts', fontDir, rel);
        if (entry.isDirectory()) {
            copyFontDir(fontDir, rel);
        } else if (entry.name.endsWith('.css')) {
            // Skip font CSS files; @font-face rules are already inlined inside dist/theme/*.css.
            continue;
        } else {
            copyFile(from, to);
            if (entry.name.endsWith('.woff')) {
                const source = path.join(sourceDir, from);
                const dataUri = `data:font/woff;base64,${fs.readFileSync(source).toString('base64')}`;
                const resourcePath = `keynote/theme/fonts/${[fontDir, rel.replace(/\\/g, '/')].join('/')}`;
                fontDataUriMap.set(dataUri, `#{resource['primefaces-extensions:${resourcePath}']}`);
            }
        }
    }
}

fs.rmSync(outputDir, { recursive: true, force: true });
fs.mkdirSync(outputDir, { recursive: true });

for (const [from, to] of distFiles) {
    copyFile(from, path.join(outputDir, to));
}

const fontsDir = path.join(sourceDir, 'css', 'theme', 'fonts');
if (!fs.existsSync(fontsDir)) {
    throw new Error(`Expected Reveal.js fonts directory is missing: ${fontsDir}. The upstream package layout may have changed.`);
}
const fontDirs = fs.readdirSync(fontsDir, { withFileTypes: true })
    .filter(entry => entry.isDirectory())
    .map(entry => entry.name)
    .sort();
if (fontDirs.length === 0) {
    throw new Error(`Unexpected number of Reveal.js font directories (0) in ${fontsDir}.`);
}
for (const fontDir of fontDirs) {
    copyFontDir(fontDir);
}
if (fontDataUriMap.size === 0) {
    throw new Error(`No Reveal.js .woff font files found in ${fontsDir}.`);
}

const themesDir = path.join(sourceDir, 'dist', 'theme');
if (!fs.existsSync(themesDir)) {
    throw new Error(`Expected Reveal.js theme directory is missing: ${themesDir}. The upstream package layout may have changed.`);
}
const themeFiles = fs.readdirSync(themesDir).filter(file => file.endsWith('.css')).sort();
if (themeFiles.length < 11) {
    throw new Error(`Unexpected number of Reveal.js themes (${themeFiles.length}).`);
}
for (const file of themeFiles) {
    copyFile(path.join('dist', 'theme', file), path.join(outputDir, 'theme', file), content => rewriteThemeUrls(content, file));
}
if (replacedFontCount === 0) {
    throw new Error(`Expected inlined font references in ${themesDir}, but none were replaced.`);
}

console.log(`Copied Reveal.js resources to ${outputDir} (${themeFiles.length} themes, ${fontDirs.length} font directories, ${replacedFontCount} inlined font references deduplicated).`);
