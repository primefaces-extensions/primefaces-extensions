// Usage: node check-showcase.mjs <documentviewer showcase url> [screenshot dir]   (needs puppeteer-core; CHROME env = browser path)
// Loads the DocumentViewer showcase page and reports per-iframe PDF.js status, console errors and failed requests.
import puppeteer from "puppeteer-core";

const url = process.argv[2];
const shotDir = process.argv[3] || ".";
const browser = await puppeteer.launch({
    executablePath: process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe",
    headless: true,
    args: ["--window-size=1400,1000"]
});
const page = await browser.newPage();
await page.setViewport({ width: 1400, height: 1000 });
const logs = [];
page.on("console", (m) => {
    if (["error", "warn", "warning"].includes(m.type())) logs.push(`[${m.type()}] ${m.text()}`);
});
page.on("pageerror", (e) => logs.push(`[pageerror] ${e.message}`));
page.on("requestfailed", (r) => logs.push(`[requestfailed] ${r.url()} ${r.failure()?.errorText}`));
page.on("response", (r) => {
    if (r.status() >= 400) logs.push(`[http ${r.status()}] ${r.url()}`);
});
// worker console
page.on("workercreated", (w) => w.on("console", (m) => logs.push(`[worker ${m.type()}] ${m.text()}`)));

await page.goto(url, { waitUntil: "networkidle2", timeout: 120000 });
// trigger deferred panels
for (let y = 0; y < 6000; y += 400) {
    await page.evaluate((yy) => window.scrollTo(0, yy), y);
    await new Promise((r) => setTimeout(r, 300));
}
await new Promise((r) => setTimeout(r, 6000));

async function report(label) {
    for (const f of page.frames()) {
        if (!f.url().includes("pdfviewer.html")) continue;
        const info = await f.evaluate(() => {
            const app = window.PDFViewerApplication;
            return {
                lang: document.documentElement.lang,
                pages: app?.pdfDocument?.numPages ?? null,
                canvases: document.querySelectorAll(".page canvas").length,
                textSpans: document.querySelectorAll(".textLayer span").length,
                page: app?.page,
                pageLabel: document.querySelector("#numPages")?.textContent,
                findTitle: document.querySelector("#viewFindButton")?.getAttribute("title"),
                error: document.querySelector("#errorWrapper:not([hidden])")?.textContent || null
            };
        }).catch((e) => ({ evalError: e.message }));
        console.log(label, f.url().split("#")[1], JSON.stringify(info));
    }
}
await report("initial");
await page.screenshot({ path: `${shotDir}/initial.png`, fullPage: true });

// other tabs of the basic example
for (const title of ["Resource", "StreamedContent"]) {
    const tab = await page.$(`xpath///a[normalize-space()='${title}']`);
    if (tab) {
        await tab.click();
        await new Promise((r) => setTimeout(r, 5000));
        await report(title);
    }
}
// German locale in the advanced example
const de = await page.$("xpath///label[normalize-space()='German']");
if (de) {
    await de.click();
    await new Promise((r) => setTimeout(r, 6000));
    await report("de");
}
await page.screenshot({ path: `${shotDir}/final.png`, fullPage: true });
console.log("--- console/network problems ---");
console.log([...new Set(logs)].join("\n") || "(none)");
await browser.close();
