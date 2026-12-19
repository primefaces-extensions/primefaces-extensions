'use strict';

const fs = require('fs');
const path = require('path');
const esbuild = require('esbuild');

const projectDir = path.resolve(__dirname, '..');
const entryFile = path.join(projectDir, 'src', 'entry.js');
const excalidrawProdDir = path.join(projectDir, 'node_modules', '@excalidraw', 'excalidraw', 'dist', 'prod');
const outputDir = process.argv[2]
    ? path.resolve(process.argv[2])
    : path.resolve(projectDir, '..', '..', 'target', 'generated-sources', 'whiteboard');
// The esbuild meta file lists the npm packages that are really bundled, read by src/sbom/sbom.mjs for the SBOM.
// Outside outputDir, so it is not shipped.
const metafilePath = path.resolve(projectDir, '..', '..', 'target', 'sbom', 'whiteboard.metafile.json');

const INLINE_FONT_FAMILIES = new Set([
    'Cascadia',
    'ComicShanns',
    'Excalifont',
    'Liberation',
    'Lilita',
    'Nunito',
    'Virgil'
]);

const FONT_REF_PATTERN = /"\.\/fonts\/([A-Za-z0-9_-]+)\/([^"]+\.woff2)"/g;

function createInlineCanvasFontsPlugin() {
    return {
        name: 'inline-excalidraw-fonts',
        setup(build) {
            build.onLoad({ filter: /@excalidraw[\\/]excalidraw[\\/]dist[\\/]prod[\\/].*\.js$/ }, async (args) => {
                let contents = await fs.promises.readFile(args.path, 'utf8');
                let modified = false;
                if (contents.includes('(window,"unload",')) {
                    contents = contents.replaceAll('(window,"unload",', '(window,"pagehide",');
                    modified = true;
                }
                if (contents.includes('./fonts/')) {
                    contents = contents.replace(FONT_REF_PATTERN, (match, family, file) => {
                        if (!INLINE_FONT_FAMILIES.has(family)) {
                            return match;
                        }
                        const fontPath = path.join(excalidrawProdDir, 'fonts', family, file);
                        if (!fs.existsSync(fontPath)) {
                            throw new Error(`Expected Excalidraw font asset is missing: ${fontPath}`);
                        }
                        const encoded = fs.readFileSync(fontPath).toString('base64');
                        return `"data:font/woff2;base64,${encoded}"`;
                    });
                    modified = true;
                }
                return modified ? { contents, loader: 'js' } : null;
            });
        }
    };
}

async function run() {
    if (!fs.existsSync(excalidrawProdDir)) {
        throw new Error(`Expected Excalidraw dist directory is missing: ${excalidrawProdDir}`);
    }

    fs.rmSync(outputDir, { recursive: true, force: true });
    fs.mkdirSync(outputDir, { recursive: true });

    const outJs = path.join(outputDir, '0-excalidraw.min.js');

    const result = await esbuild.build({
        absWorkingDir: projectDir,
        metafile: true,
        entryPoints: [entryFile],
        bundle: true,
        minify: true,
        format: 'iife',
        target: ['es2020'],
        conditions: ['production'],
        define: {
            'process.env.NODE_ENV': '"production"'
        },
        loader: {
            '.woff2': 'dataurl'
        },
        outfile: outJs,
        plugins: [createInlineCanvasFontsPlugin()]
    });

    fs.mkdirSync(path.dirname(metafilePath), { recursive: true });
    fs.writeFileSync(metafilePath, JSON.stringify(result.metafile), 'utf8');

    const outCss = path.join(outputDir, '0-excalidraw.min.css');
    if (!fs.existsSync(outJs) || !fs.existsSync(outCss)) {
        throw new Error(`Expected Whiteboard bundle outputs are missing in ${outputDir}`);
    }

    console.log(`Built Excalidraw whiteboard resources in ${outputDir}.`);
}

run().catch((err) => {
    console.error(err);
    process.exit(1);
});
