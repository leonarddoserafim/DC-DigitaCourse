import { mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const playwright = await import(
  new URL('../../frontend/node_modules/playwright/index.mjs', import.meta.url)
);
const { chromium } = playwright;

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({ viewport: { width: 1280, height: 720 }, deviceScaleFactor: 1 });

await page.goto(pathToFileURL(join(here, 'index.html')).href, { waitUntil: 'networkidle' });
await page.evaluate(async () => {
  await document.fonts.ready;
  await Promise.all(
    Array.from(document.images).map((image) => {
      if (image.complete) return Promise.resolve();
      return new Promise((resolve) => {
        image.addEventListener('load', resolve, { once: true });
        image.addEventListener('error', resolve, { once: true });
      });
    }),
  );
});

const pdfPath = join(here, 'digitacourse-apresentacao.pdf');
await page.pdf({
  path: pdfPath,
  width: '1280px',
  height: '720px',
  printBackground: true,
  preferCSSPageSize: true,
});
console.log(`PDF gerado: ${pdfPath}`);

if (process.argv.includes('--preview')) {
  const previewDir = join(here, 'preview');
  mkdirSync(previewDir, { recursive: true });
  await page.addStyleTag({
    content: '.hud,.progressbar{display:none!important}.slide{animation:none!important}',
  });

  const total = await page.locator('.slide').count();
  for (let index = 0; index < total; index += 1) {
    await page.evaluate((activeIndex) => {
      document.querySelectorAll('.slide').forEach((slide, slideIndex) => {
        slide.classList.toggle('is-active', slideIndex === activeIndex);
      });
    }, index);
    await page.waitForTimeout(80);
    const file = join(previewDir, `${String(index + 1).padStart(2, '0')}.png`);
    await page.screenshot({ path: file });
  }
  console.log(`Prévias geradas em: ${previewDir}`);
}

await browser.close();
