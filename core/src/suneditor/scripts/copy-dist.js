'use strict';

const fs = require('fs');
const path = require('path');

const sourceDir = path.resolve(__dirname, '..', 'node_modules', 'suneditor');
const outputDir = process.argv[2]
    ? path.resolve(process.argv[2])
    : path.resolve(__dirname, '..', '..', '..', 'target', 'generated-sources', 'suneditor');

const distFiles = [
    ['dist/suneditor.min.js', '0-suneditor.min.js'],
    ['dist/suneditor.min.css', '0-suneditor.min.css'],
    ['dist/suneditor-contents.min.css', '0-suneditor-contents.min.css']
];

function copyFile(from, to) {
    const source = path.join(sourceDir, from);
    if (!fs.existsSync(source)) {
        throw new Error(`Expected SunEditor asset is missing: ${source}. The upstream package layout may have changed.`);
    }
    fs.mkdirSync(path.dirname(to), { recursive: true });
    fs.copyFileSync(source, to);
}

function copyAll(sourcePattern, targetDir, filter) {
    const dir = path.join(sourceDir, sourcePattern);
    if (!fs.existsSync(dir)) {
        throw new Error(`Expected SunEditor directory is missing: ${dir}. The upstream package layout may have changed.`);
    }
    const files = fs.readdirSync(dir).filter(filter).sort();
    for (const file of files) {
        copyFile(path.join(sourcePattern, file), path.join(outputDir, targetDir, file));
    }
    return files.length;
}

fs.rmSync(outputDir, { recursive: true, force: true });
fs.mkdirSync(outputDir, { recursive: true });

for (const [from, to] of distFiles) {
    copyFile(from, path.join(outputDir, to));
}

const languages = copyAll('src/langs', 'lang', file => file.endsWith('.js') && file !== 'index.js');
const themes = copyAll('src/themes', 'themes', file => file.endsWith('.css'));

if (languages < 20 || themes < 4) {
    throw new Error(`Unexpected number of SunEditor languages (${languages}) or themes (${themes}).`);
}

console.log(`Copied SunEditor resources to ${outputDir} (${languages} languages, ${themes} themes).`);
