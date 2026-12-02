'use strict';

const fs = require('fs');
const path = require('path');

const nodeModulesDir = path.resolve(__dirname, '..', 'node_modules');
const outputDir = process.argv[2]
    ? path.resolve(process.argv[2])
    : path.resolve(__dirname, '..', '..', '..', 'target', 'generated-sources', 'orgchart');

const distFiles = [
    ['orgchart/dist/js/orgchart.min.js', '0-orgchart.min.js'],
    ['orgchart/dist/css/orgchart.min.css', '0-orgchart.min.css'],
    ['html2canvas/dist/html2canvas.min.js', '1-html2canvas.min.js'],
    ['jspdf/dist/jspdf.umd.min.js', '2-jspdf.js']
];

function copyFile(from, to) {
    const source = path.join(nodeModulesDir, from);
    if (!fs.existsSync(source)) {
        throw new Error(`Expected OrgChart asset is missing: ${source}. The upstream package layout may have changed.`);
    }
    fs.mkdirSync(path.dirname(to), { recursive: true });
    if (from.endsWith('.js')) {
        const content = fs.readFileSync(source, 'utf8').replace(/\r?\n\/\/# sourceMappingURL=[^\r\n]*\r?\n?$/, '\n');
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

console.log(`Copied OrgChart resources to ${outputDir}.`);
