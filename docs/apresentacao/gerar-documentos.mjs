import { mkdirSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const frontendRequire = createRequire(new URL('../../frontend/package.json', import.meta.url));
const { PDFDocument } = frontendRequire('pdf-lib');
const PptxGenJS = frontendRequire('pptxgenjs');

const playwright = await import(
  new URL('../../frontend/node_modules/playwright/index.mjs', import.meta.url)
);
const { chromium } = playwright;

const renderDir = join(tmpdir(), 'digitacourse-deck-render');
rmSync(renderDir, { recursive: true, force: true });
mkdirSync(renderDir, { recursive: true });

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({
  viewport: { width: 1280, height: 720 },
  deviceScaleFactor: 2,
});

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

await page.addStyleTag({
  content: `
    .hud, .progressbar, .overlay, .overview, .help { display: none !important; }
    .slide, .slide.is-active { animation: none !important; transition: none !important; }
    html, body { background: #fff !important; overflow: hidden !important; }
  `,
});

const total = await page.locator('.slide').count();
const images = [];

for (let index = 0; index < total; index += 1) {
  await page.evaluate((activeIndex) => {
    const slides = Array.from(document.querySelectorAll('.slide'));
    slides.forEach((slide, slideIndex) => {
      slide.classList.toggle('is-active', slideIndex === activeIndex);
      slide.setAttribute('aria-hidden', slideIndex === activeIndex ? 'false' : 'true');
    });
  }, index);
  await page.waitForTimeout(120);

  const file = join(renderDir, `slide-${String(index + 1).padStart(2, '0')}.jpg`);
  await page.locator('.slide.is-active').screenshot({
    path: file,
    type: 'jpeg',
    quality: 95,
  });
  images.push(file);
  process.stdout.write(`Renderizado ${index + 1}/${total}\r`);
}

await browser.close();
process.stdout.write('\n');

function readSpeakerNotes() {
  const source = readFileSync(join(here, 'roteiro-arguicao.md'), 'utf8');
  const notes = new Map();
  let current = null;
  let buffer = [];

  const flush = () => {
    if (current !== null) {
      const text = buffer
        .join('\n')
        .replace(/^---$/gm, '')
        .replace(/\*\*(.*?)\*\*/g, '$1')
        .replace(/\n{3,}/g, '\n\n')
        .trim();
      if (text) notes.set(current, text);
    }
  };

  for (const line of source.split(/\r?\n/)) {
    const slideMatch = line.match(/^### Slide (\d+)\b/);
    if (slideMatch) {
      flush();
      current = Number(slideMatch[1]);
      buffer = [];
      continue;
    }
    if (current !== null && /^##\s/.test(line)) {
      flush();
      current = null;
      buffer = [];
      continue;
    }
    if (current !== null) buffer.push(line);
  }
  flush();
  return notes;
}

const speakerNotes = readSpeakerNotes();

const pdf = await PDFDocument.create();
pdf.setTitle('DigitaCourse - Apresentacao');
pdf.setAuthor('DigitaCourse');
pdf.setSubject('Avaliacao de projeto - Fatec Praia Grande');
pdf.setCreator('DigitaCourse');
pdf.setProducer('DigitaCourse');

for (const file of images) {
  const bytes = readFileSync(file);
  const image = await pdf.embedJpg(bytes);
  const pdfPage = pdf.addPage([960, 540]);
  pdfPage.drawImage(image, { x: 0, y: 0, width: 960, height: 540 });
}

const pdfPath = join(here, 'digitacourse-apresentacao.pdf');
writeFileSync(pdfPath, await pdf.save());

const pptx = new PptxGenJS();
pptx.defineLayout({ name: 'DIGITACOURSE', width: 13.333, height: 7.5 });
pptx.layout = 'DIGITACOURSE';
pptx.author = 'DigitaCourse';
pptx.company = 'DigitaCourse';
pptx.subject = 'Avaliacao de projeto - Fatec Praia Grande';
pptx.title = 'DigitaCourse - Apresentacao';
pptx.lang = 'pt-BR';

images.forEach((file, index) => {
  const slide = pptx.addSlide();
  slide.background = { color: 'F6F2E9' };
  slide.addImage({
    path: file,
    x: 0,
    y: 0,
    w: 13.333,
    h: 7.5,
    altText: `Slide ${index + 1} da apresentacao do DigitaCourse`,
  });
  const notes = speakerNotes.get(index + 1);
  if (notes) slide.addNotes(notes);
});

const pptxPath = join(here, 'digitacourse-apresentacao.pptx');
await pptx.writeFile({ fileName: pptxPath });

const mb = (file) => (statSync(file).size / 1024 / 1024).toFixed(2);
console.log(`PDF:  ${pdfPath} (${mb(pdfPath)} MB, ${images.length} paginas)`);
console.log(`PPTX: ${pptxPath} (${mb(pptxPath)} MB, ${images.length} slides)`);
console.log(`Imagens temporarias: ${renderDir}`);
