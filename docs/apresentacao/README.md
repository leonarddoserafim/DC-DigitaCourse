# Apresentação — DigitaCourse

Material de avaliação do projeto: um deck navegável em HTML 16:9, o PDF correspondente e um roteiro de arguição.

| Arquivo | Uso |
| --- | --- |
| [`index.html`](index.html) | Deck navegável, com diagramas SVG e capturas reais |
| [`digitacourse-apresentacao.pdf`](digitacourse-apresentacao.pdf) | PDF de contingência e envio |
| [`roteiro-arguicao.md`](roteiro-arguicao.md) | Falas por slide, critérios, perguntas e checklist |
| [`preview/`](preview/) | 18 prévias PNG dos slides |

---

## 1. Como abrir

Não precisa de servidor: abra `index.html` no navegador (Chrome, Edge ou Firefox). As fontes e imagens são locais, então o deck funciona sem internet.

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
├── gerar-pdf.mjs               # PDF e prévias via Playwright
├── digitacourse-apresentacao.pdf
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

## 5. Gerar PDF e prévias

O script usa o Playwright já instalado em `frontend/node_modules` e o Chromium do Playwright. Rode a partir da raiz do repositório:

```bash
node docs/apresentacao/gerar-pdf.mjs --preview
```

Saídas:

- `docs/apresentacao/digitacourse-apresentacao.pdf`
- `docs/apresentacao/preview/01.png` … `18.png`

Sem `--preview`, apenas o PDF é gerado. O PDF usa página de 1280 × 720 px e preserva o fundo dos slides.

Se o Chromium não estiver instalado:

```bash
cd frontend
npx playwright install chromium
```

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
- O PDF é a versão estática; a impressão usa `print.css` para manter 16:9.
- Para imprimir pelo navegador: `Ctrl+P` → paisagem → margens nenhuma → gráficos de fundo ativados.

---

## 8. Solução de problemas

| Problema | Solução |
| --- | --- |
| Fontes diferentes | Confirme que `assets/fonts/` existe e que o arquivo foi aberto pelo caminho local |
| Imagens quebradas | Abra a partir de `docs/apresentacao/index.html`; os caminhos são relativos a `docs/assets/` |
| PDF desatualizado | Rode `node docs/apresentacao/gerar-pdf.mjs --preview` |
| Playwright não encontrado | `cd frontend && npm ci && npx playwright install chromium` |
| Slide cortado no projetor | Use `F` para tela cheia; o deck escala para 16:9 |
| Texto embaralhado após editar | Salve os arquivos como UTF-8 sem BOM |

---

## 9. Edição

- O deck é auto-contido: não usa CDN, framework de slides ou dependência de runtime.
- Cada slide é uma `<section class="slide" data-title="...">`.
- A numeração do rodapé é preenchida pelo `deck.js`; não edite o número à mão.
- Novos slides entram antes de `<!-- SLIDES_CONTINUE -->` e o total do HUD é calculado em tempo de execução.
- Mantenha os textos em pt-BR e os números alinhados com `README.md`, `docs/etapas/` e `docs/entregas/`.
