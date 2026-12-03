# Apresentação — DigitaCourse

Material de avaliação do projeto: um deck navegável em HTML 16:9, um PPTX e um PDF autônomos e um roteiro de arguição.

| Arquivo | Uso |
| --- | --- |
| [`digitacourse-apresentacao.pptx`](digitacourse-apresentacao.pptx) | **Recomendado para apresentar em outra máquina.** 18 slides 16:9 com o visual do deck e as falas do roteiro nas notas |
| [`digitacourse-apresentacao.pdf`](digitacourse-apresentacao.pdf) | PDF de contingência e envio; 18 páginas idênticas aos slides |
| [`index.html`](index.html) | Deck navegável, com diagramas SVG e capturas reais; exige a pasta completa |
| [`roteiro-arguicao.md`](roteiro-arguicao.md) | Falas por slide, critérios, perguntas e checklist |
| [`preview/`](preview/) | 18 prévias PNG dos slides |

> **Nota de escopo:** o deck foi gerado em 02/12/2026 e retrata o projeto até a Entrega 05. As Entregas 06 a 11 foram implementadas depois e estão documentadas no [roadmap de entregas](../entregas/README.md); o deck não foi regerado para preservar a versão validada para a banca.

---

## 1. Como abrir

### Em outra máquina (recomendado)

Copie **apenas um arquivo** para o computador da banca ou para um pen drive:

- `digitacourse-apresentacao.pptx` — abre no PowerPoint, LibreOffice Impress ou Google Slides. É a opção recomendada: tem 18 slides 16:9 e as falas do roteiro nas notas do apresentador.
- `digitacourse-apresentacao.pdf` — abre em qualquer leitor de PDF e serve como contingência.

Os dois são autônomos: não dependem do repositório, das fontes locais, do navegador ou de internet. O visual já está renderizado dentro do arquivo.

Para apresentar com o PPTX:

1. Abra o arquivo no PowerPoint.
2. Pressione `F5` para iniciar a apresentação.
3. Use `→` ou `Espaço` para avançar. Se houver dois monitores, ative o **Modo Apresentador** para ver as notas.
4. Deixe o PDF aberto em outra janela como plano B.

### No computador de desenvolvimento (HTML)

Não precisa de servidor: abra `index.html` no navegador (Chrome, Edge ou Firefox). As fontes e imagens são locais, então o deck funciona sem internet. **A pasta `docs/apresentacao/` e `docs/assets/` precisam estar juntas**; copiar só o `index.html` quebra fontes e imagens.

```text
docs/apresentacao/index.html
```

Para apresentar:

1. Abra o arquivo no navegador.
2. Pressione `F` para tela cheia.
3. Use `→` ou `Espaço` para avançar.
4. Deixe o PDF aberto em outra janela como contingência.

---

## 2. Atalhos

| Tecla | Ação |
| --- | --- |
| `→`, `Espaço`, `PageDown` | Próximo slide |
| `←`, `PageUp` | Slide anterior |
| `Home` / `End` | Primeiro / último slide |
| `O` | Visão geral dos 18 slides |
| `?` | Ajuda |
| `F` | Entrar ou sair da tela cheia |
| `Esc` | Fechar painéis |
| Swipe horizontal | Navegar em telas de toque |

O endereço guarda o slide atual (`#slide-7`, por exemplo), então dá para retomar de onde parou.

---

## 3. Estrutura

```text
docs/apresentacao/
├── index.html                  # 18 slides
├── styles.css                  # base visual, HUD, overlays e componentes
├── slides.css                  # estilos dos slides 1–7
├── slides2.css                 # estilos dos slides 8–18
├── print.css                   # impressão em 1280 × 720
├── deck.js                     # navegação, hash, overview e fullscreen
├── gerar-previas.mjs           # prévias PNG via Playwright
├── gerar-documentos.mjs        # PDF e PPTX autônomos em alta resolução
├── digitacourse-apresentacao.pdf
├── digitacourse-apresentacao.pptx
├── roteiro-arguicao.md
├── preview/                    # 01.png … 18.png
└── assets/fonts/               # Sora, Inter e JetBrains Mono (woff2)
```

As capturas usadas nos slides vêm de `docs/assets/etapa-03/` e `docs/assets/etapa-01/`.

---

## 4. Roteiro dos slides

| # | Slide | Bloco |
| --- | --- | --- |
| 01 | Capa | Abertura |
| 02 | A ideia | Ideia |
| 03 | O produto em uma jornada | Ideia |
| 04 | Personas e escopo | Ideia |
| 05 | Requisitos | Documentação e modelagem |
| 06 | Casos de uso | Documentação e modelagem |
| 07 | MER | Documentação e modelagem |
| 08 | Arquitetura | Arquitetura e stack |
| 09 | Stack e justificativas | Arquitetura e stack |
| 10 | Decisões de engenharia | Arquitetura e stack |
| 11 | PoC: uma requisição real | Prova de conceito |
| 12 | PoC: evidências | Prova de conceito |
| 13 | Qualidade e acessibilidade | Realizado |
| 14 | Gestão e versionamento | Realizado |
| 15 | O que foi feito | Realizado |
| 16 | Próximos passos | Próximos passos |
| 17 | Limites e postura | Próximos passos |
| 18 | Fechamento | Encerramento |

---

## 5. Gerar PDF, PPTX e prévias

O gerador principal renderiza cada slide em JPEG de 2560 × 1440 e monta os dois documentos com esse visual. Rode a partir da raiz do repositório:

```bash
node docs/apresentacao/gerar-documentos.mjs
```

Saídas:

- `docs/apresentacao/digitacourse-apresentacao.pdf` — 18 páginas 16:9;
- `docs/apresentacao/digitacourse-apresentacao.pptx` — 18 slides com as notas do roteiro.

O PDF e o PPTX usam imagens em alta resolução para preservar fontes, diagramas e capturas exatamente como no HTML. Por isso, o texto não é editável dentro do PowerPoint/PDF; para mudar conteúdo, edite o HTML e gere novamente.

O script usa o Playwright de `frontend/node_modules` e as bibliotecas `pdf-lib` e `pptxgenjs`. Se alguma não estiver instalada:

```bash
cd frontend
npm install --no-save --no-package-lock pdf-lib pptxgenjs
npx playwright install chromium
```

As imagens temporárias ficam em `%TEMP%\digitacourse-deck-render`; o repositório recebe apenas os documentos finais.

As prévias PNG são geradas pelo script separado:

```bash
node docs/apresentacao/gerar-previas.mjs
```

Saída: `docs/apresentacao/preview/01.png` … `18.png`.

---

## 6. Demo

A apresentação usa a conta de demonstração do projeto:

```text
E-mail: marina@digitacourse.com
Senha:  demo1234
```

Antes da banca, confirme que PostgreSQL, backend e front-end estão no ar e que a demo foi restaurada. O passo a passo está no [`roteiro-arguicao.md`](roteiro-arguicao.md), seção 5.

---

## 7. Acessibilidade e impressão

- Navegação por teclado, foco visível nos controles e região `aria-live` para anunciar o slide atual.
- Respeita `prefers-reduced-motion`: animações são reduzidas.
- O PDF e o PPTX são versões estáticas com os slides renderizados; o HTML continua sendo a fonte editável.
- A impressão do HTML usa `print.css` para manter 16:9. Para imprimir pelo navegador: `Ctrl+P` → paisagem → margens nenhuma → gráficos de fundo ativados.

---

## 8. Solução de problemas

| Problema | Solução |
| --- | --- |
| Fontes diferentes | Confirme que `assets/fonts/` existe e que o arquivo foi aberto pelo caminho local |
| Imagens quebradas | Abra a partir de `docs/apresentacao/index.html`; os caminhos são relativos a `docs/assets/` |
| PDF ou PPTX desatualizado | Rode `node docs/apresentacao/gerar-documentos.mjs` |
| PDF antigo com formatação quebrada | O arquivo atual é gerado por imagens; não use o antigo fluxo de `print.css` |
| Quero editar o texto do PPTX | Edite o `index.html` e rode o gerador; os documentos finais são visuais, não editáveis |
| Playwright não encontrado | `cd frontend && npm ci && npx playwright install chromium` |
| Slide cortado no projetor | No PPTX, use `F5`; no HTML, use `F` para tela cheia; ambos são 16:9 |
| Texto embaralhado após editar | Salve os arquivos como UTF-8 sem BOM |

---

## 9. Edição

- O deck não usa CDN, framework de slides ou dependência de runtime, mas precisa da pasta `docs/apresentacao/` e de `docs/assets/` juntas.
- Cada slide é uma `<section class="slide" data-title="...">`.
- A numeração do rodapé é preenchida pelo `deck.js`; não edite o número à mão.
- Novos slides entram antes de `<!-- SLIDES_CONTINUE -->` e o total do HUD é calculado em tempo de execução.
- Depois de editar o HTML ou o CSS, rode `gerar-documentos.mjs` para atualizar PDF/PPTX e `gerar-previas.mjs` para atualizar as prévias.
- Mantenha os textos em pt-BR e os números alinhados com `README.md`, `docs/etapas/` e `docs/entregas/`.
