'use strict';

const fs = require('fs');
const path = require('path');

const sourceDir = path.resolve(__dirname, '..', 'node_modules', 'easymde');
const outputDir = process.argv[2]
    ? path.resolve(process.argv[2])
    : path.resolve(__dirname, '..', '..', '..', 'target', 'generated-sources', 'markdowneditor');

const distFiles = [
    ['dist/easymde.min.js', '0-easymde.min.js'],
    ['dist/easymde.min.css', '0-easymde.min.css']
];

function copyFile(from, to) {
    const source = path.join(sourceDir, from);
    if (!fs.existsSync(source)) {
        throw new Error(`Expected EasyMDE asset is missing: ${source}. The upstream package layout may have changed.`);
    }
    fs.mkdirSync(path.dirname(to), { recursive: true });
    if (from.endsWith('.js')) {
        const content = fs.readFileSync(source, 'utf8').replace(/\r?\n\/\/# sourceMappingURL=[^\r\n]*\r?\n?$/, '\n');
        fs.writeFileSync(to, content, 'utf8');
    } else if (from.endsWith('.css')) {
        const content = fs.readFileSync(source, 'utf8').replace(/\r?\n\/\*# sourceMappingURL=[^\r\n]*\*\/\r?\n?$/, '\n');
        fs.writeFileSync(to, content, 'utf8');
    } else {
        fs.copyFileSync(source, to);
    }
}

fs.rmSync(outputDir, { recursive: true, force: true });
fs.mkdirSync(outputDir, { recursive: true });

for (const [from, to] of distFiles) {
    copyFile(from, path.join(outputDir, to));
}

console.log(`Copied EasyMDE resources to ${outputDir}.`);
