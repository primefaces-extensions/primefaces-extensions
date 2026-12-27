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
    ['plugin/markdown/markdown.js', 'plugin/markdown/markdown.js']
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

function rewriteThemeUrls(content) {
    return stripSourceMapComment(content, true).replace(
        /url\(\s*(['"]?)\.\/fonts\/([^'")]+)\1\s*\)/g,
        'url("#{resource[\'primefaces-extensions:keynote/theme/fonts/$2\']}")'
    );
}

function rewriteFontCssUrls(content, fontDir) {
    return stripSourceMapComment(content, true).replace(
        /url\(\s*(['"]?)\.\/([^'"?#)]+)([^'")]*)\1\s*\)/g,
        (_, _quote, file, suffix) => {
            const hash = suffix.startsWith('?') ? suffix.slice(1) : suffix;
            return `url("#{resource['primefaces-extensions:keynote/theme/fonts/${fontDir}/${file}']}${hash}")`;
        }
    );
}

function copyFontDir(fontDir, currentRelative = '') {
    const sourceSubDir = path.join(sourceDir, 'dist', 'theme', 'fonts', fontDir, currentRelative);
    const entries = fs.readdirSync(sourceSubDir, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name));
    for (const entry of entries) {
        const rel = currentRelative ? path.join(currentRelative, entry.name) : entry.name;
        const from = path.join('dist', 'theme', 'fonts', fontDir, rel);
        const to = path.join(outputDir, 'theme', 'fonts', fontDir, rel);
        if (entry.isDirectory()) {
            copyFontDir(fontDir, rel);
        } else if (entry.name.endsWith('.css')) {
            const dirPrefix = currentRelative ? `${fontDir}/${currentRelative.replace(/\\/g, '/')}` : fontDir;
            copyFile(from, to, content => rewriteFontCssUrls(content, dirPrefix));
        } else {
            copyFile(from, to);
        }
    }
}

fs.rmSync(outputDir, { recursive: true, force: true });
fs.mkdirSync(outputDir, { recursive: true });

for (const [from, to] of distFiles) {
    copyFile(from, path.join(outputDir, to));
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
    copyFile(path.join('dist', 'theme', file), path.join(outputDir, 'theme', file), rewriteThemeUrls);
}

const fontsDir = path.join(themesDir, 'fonts');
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

console.log(`Copied Reveal.js resources to ${outputDir} (${themeFiles.length} themes, ${fontDirs.length} font directories).`);
