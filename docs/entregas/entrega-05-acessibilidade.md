# Entrega 05 — Acessibilidade automatizada e revisão assistiva

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 29/11/2026 |
| **Data** | 26–29/11/2026 |
| **Fase** | Fundação e qualidade |
| **Dependências** | Entrega 04 |
| **Stack** | Playwright 1.65.1, `@axe-core/playwright` 4.14.1, axe-core, Chromium, Node.js 22 na CI, NVDA/VoiceOver no roteiro manual |
| **Commit de implementação** | `69e3a2d` |
| **Documento mestre** | [Roadmap de 20 entregas](README.md) |

---

## 1. Objetivo

Colocar a acessibilidade das rotas principais sob verificação reproduzível, combinando auditoria automatizada e revisão manual. A entrega cobre:

- auditoria com axe-core nas rotas públicas e autenticadas, em desktop e mobile;
- navegação por teclado nos fluxos que sustentam o produto;
- revisão de foco, ordem de tabulação, menus, contraste, tamanhos de alvo e estados de erro;
- respeito a `prefers-reduced-motion`;
- roteiro manual para NVDA e VoiceOver;
- gate de acessibilidade na CI para impedir regressões críticas e sérias.

A referência adotada é o nível AA das WCAG 2.0, 2.1 e 2.2. A entrega **não** é uma certificação de conformidade.

---

## 2. Escopo entregue

- `@axe-core/playwright` integrado à suíte Playwright existente.
- 12 testes de acessibilidade, com **33 varreduras axe** em **15 rotas** distintas.
- Rotas públicas: `/`, `/entrar`, `/cadastro`, `/recuperar-senha` e `/rota-inexistente`.
- Rotas autenticadas: `/app`, `/app/trilhas`, `/app/trilhas/fundamentos`, `/app/praticar/fund-01`, `/app/progresso`, `/app/desafios`, `/app/conquistas`, `/app/ranking`, `/app/notificacoes` e `/app/perfil`.
- Varreduras em desktop (1280 × 900) e mobile (390 × 844).
- Auditoria de estados abertos: menu lateral, painel de notificações, confirmação de progresso e erro de perfil.
- Auditoria dos estados de erro de login, cadastro, confirmação de senha, termos e recuperação de senha.
- Auditoria do resultado da prática.
- Testes de teclado para skip links, menu mobile da landing, menu lateral, notificações, login demo e prática completa.
- Teste de `prefers-reduced-motion` na landing e no painel.
- Correções de produto para os achados, sem desativar regras de acessibilidade.
- Roteiro manual para NVDA e VoiceOver.
- Job `Acessibilidade - auditoria automatizada` na CI.
- Separação dos projetos Playwright `chromium` (fluxos) e `accessibility` (auditoria).

**Fora de escopo:** certificação WCAG completa, execução real com todos os leitores de tela e navegadores, testes com pessoas com deficiência, dispositivos móveis reais e aplicativo nativo.

---

## 3. Decisões

### 3.1 Gate por impacto

O gate bloqueia violações com impacto `critical` ou `serious`. Violações `moderate` e `minor` são registradas no log e no relatório `axe-report.json`, mas não interrompem a CI. A decisão equilibra rigor e viabilidade: os dois níveis bloqueantes cobrem as barreiras que impedem ou comprometem o uso; os demais ficam visíveis para correção incremental.

### 3.2 Auditoria dentro do E2E

A auditoria roda no mesmo ambiente dos fluxos E2E: API Spring Boot real, PostgreSQL real e preview de produção do front-end. Isso evita uma suíte paralela com dados falsos e garante que a tela auditada é a mesma que o aluno usa.

### 3.3 Dois projetos Playwright

O projeto `chromium` executa os 11 fluxos e ignora `accessibility.spec.js`. O projeto `accessibility` executa apenas o spec de acessibilidade. A separação permite:

- `npm run test:e2e` — todos os 23 testes;
- `npm run test:e2e:flows` — 11 fluxos;
- `npm run test:a11y` — 12 testes de acessibilidade.

A CI usa os dois últimos para não executar a mesma auditoria duas vezes.

### 3.4 Corrigir a causa, não a regra

Os achados foram corrigidos no produto. A única exceção de lint é a região rolável do ranking, que precisa de `tabIndex=0` para ser alcançável por teclado; a exceção está justificada no código com `eslint-disable` pontual.

### 3.5 Foco previsível

O menu lateral usa `role="dialog"`, `aria-modal`, armadilha de foco, `inert` no conteúdo ao fundo e restauração do foco ao fechar. A restauração acontece apenas em fechamento por `Escape`, botão de fechar ou scrim. Ao navegar por um link, o foco vai para `#app-content` depois da troca de rota, evitando prender o foco no menu.

### 3.6 Contraste estável

O topbar passou a usar fundo sólido (`var(--app-paper)`) em vez de fundo translúcido com `backdrop-filter`. A transparência fazia o axe calcular contraste contra uma cor intermediária e também prejudicava a legibilidade real. Os tons de breadcrumb, sequência e meta foram ajustados para passar de 4,5:1.

### 3.7 Roteiro manual documentado, execução pendente

NVDA e VoiceOver não podem ser executados neste ambiente. O roteiro foi documentado e os fluxos equivalentes foram validados por teclado e pela árvore de acessibilidade do Chromium. A execução real com leitor de tela permanece como pendência de validação humana e está registrada no roteiro e nos critérios de aceite.

---

## 4. Correções realizadas

| Área | Achado | Correção |
| --- | --- | --- |
| Logo e link de perfil | `aria-label` substituía o texto visível, quebrando a regra de nome acessível que contém o rótulo visível | O nome do logo passou a incluir o texto visível, com complemento em `.sr-only`; o link de perfil usa `title` e mantém o nome visível |
| Rodapé | Títulos de coluna com `rgba(255, 255, 255, 0.4)` sobre fundo escuro | Cor `#8fa3b0`, com contraste adequado |
| Área de autenticação | Textos secundários com contraste insuficiente | `--muted-2: #5a6a74` no escopo de `.auth-main` |
| Topbar | Fundo translúcido e `backdrop-filter` tornavam o contraste instável | Fundo sólido `var(--app-paper)`; breadcrumb em `var(--muted)` |
| Indicadores do topbar | Sequência e meta com cores claras sobre fundos suaves | Sequência em `#a83f26`; texto da meta em `#7a4d06`, sem opacidade |
| Notificações | Cabeçalho e horário com contraste baixo; estado “não lida” apenas visual | Textos em `var(--muted)`; “Não lida.” em `.sr-only` e ícone `aria-hidden` |
| Ranking | Região rolável sem foco e sem nome | `role="region"`, `aria-label="Classificação completa do ranking"` e `tabIndex=0` |
| Menu lateral | Foco escapava para o conteúdo ao fundo; ao fechar, o foco não voltava | Diálogo modal, armadilha de foco, `inert`, restauração do foco e `visibility: hidden` quando fechado |
| Menu mobile da landing | Foco permanecia no botão ao abrir | Foco no primeiro link; retorno ao botão ao fechar |
| Painel de notificações | Região sem nome e sem foco inicial | `role="region"`, `aria-labelledby`, foco no primeiro controle e retorno ao sino |
| Skip links | Destinos sem foco programático | `tabIndex=-1` em `#conteudo`, `#auth-content` e `#app-content`; skip link também na autenticação |
| Formulários | Erros não associados aos campos | `id` no alerta, `aria-invalid` e `aria-describedby` em login, cadastro, recuperação de senha e perfil |
| Prática | Resultado não era anunciado após concluir | Foco no `h1` do resultado, com remoção do outline apenas nesse heading |
| Alvos de toque | “Marcar como lidas” com área pequena | `min-height: 24px` e padding horizontal |
| Superfícies escuras | Foco teal pouco visível no menu e na lateral de autenticação | Outline mint em `.app-sidebar` e `.auth-aside` |

---

## 5. Cobertura automatizada

### 5.1 Testes

| # | Teste | O que cobre |
| --- | --- | --- |
| 1 | Rotas públicas em desktop e mobile | 9 varreduras axe em landing, login, cadastro, recuperação e 404 |
| 2 | Rotas autenticadas em desktop | 10 varreduras axe no painel, trilhas, lição, progresso, desafios, conquistas, ranking, notificações e perfil |
| 3 | Rotas autenticadas em mobile | 5 varreduras axe nas principais rotas autenticadas |
| 4 | Menus, confirmações e erro de perfil | 4 varreduras axe com menu lateral, notificações, confirmação e erro |
| 5 | Estados de erro dos formulários públicos | 4 varreduras axe em login, senha, termos e recuperação |
| 6 | Skip link e foco visível na landing | Tab, Enter, destino do skip link e outline do logo |
| 7 | Menu mobile da landing | Abertura por Enter, foco no primeiro link, `Escape` e retorno ao botão |
| 8 | Menu lateral | Diálogo, foco inicial, ciclo de Tab, `inert`, `Escape` e restauração do foco |
| 9 | Painel de notificações | Abertura por Enter, foco no primeiro controle, `Escape` e retorno ao sino |
| 10 | Login demo por teclado | Tab até o botão, Enter, painel carregado |
| 11 | Prática por teclado | Digitação completa, foco no resultado e varredura axe do resultado |
| 12 | Movimento reduzido | Marquee, `scroll-behavior`, reveals e animação do painel |

### 5.2 Regras e relatório

- Tags: `wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa`, `wcag22a`, `wcag22aa`.
- O relatório `axe-report.json` é anexado ao teste e publicado com os artefatos do Playwright.
- Animações finitas são aguardadas por até 2 segundos antes da varredura, evitando falsos positivos de contraste durante transições.
- O gate é aplicado por `expect(blocking).toEqual([])`; a mensagem lista rota, impacto, regra e seletor.

---

## 6. Como executar

Pré-requisitos:

- PostgreSQL em `127.0.0.1:5432`;
- JDK 21 e Maven 3.9+ para a API;
- Node.js 20.19+ ou 22.12+;
- Chromium do Playwright (`npx playwright install chromium`).

```bash
cd frontend

# todos os 23 testes E2E
npm run test:e2e

# somente os 11 fluxos
npm run test:e2e:flows

# somente os 12 testes de acessibilidade
npm run test:a11y
```

O E2E cria e recria o banco `digitacourse_e2e`, restaura a conta demo antes e depois de cada teste e remove as contas criadas com o prefixo `e2e.`. As variáveis `DIGITACOURSE_E2E_DB_*` permitem apontar para outro PostgreSQL. Em Windows, use `npm.cmd` se a política de scripts bloquear os atalhos `.ps1`.

Para inspecionar uma falha:

```bash
npm run test:e2e:report
```

O anexo `axe-report.json` fica disponível no relatório do teste que falhou.

---

## 7. Roteiro manual com NVDA ou VoiceOver

### 7.1 Quando executar

Antes de uma publicação, depois de mudanças em navegação, formulários, menus, contraste ou componentes com foco, e sempre que a suíte automatizada apontar um comportamento que dependa de leitor de tela.

### 7.2 Preparação

**NVDA (Windows):**

1. Baixe o NVDA e crie uma cópia portátil em **NVDA → Ferramentas → Criar cópia portátil** para não exigir instalação.
2. Inicie o NVDA e confirme a voz em português do Brasil.
3. Use Chrome ou Edge atualizado, com zoom em 100%.
4. Deixe o console de fala aberto (**NVDA → Ferramentas → Console de fala**) para registrar o que foi anunciado.

**VoiceOver (macOS):**

1. Ative com `Command + F5`.
2. Use Safari ou Chrome atualizado.
3. Abra o rotor com `Control + Option + U` para conferir landmarks, headings, links, formulários e tabelas.
4. Use `VO` como abreviação de `Control + Option`.

**Conta e dados:**

1. Entre com a conta demo `marina@digitacourse.com` / `demo1234`.
2. Em `/app/perfil`, use **Redefinir** e confirme para partir de um estado conhecido. A restauração da demo também pode ser usada.
3. Registre navegador, sistema, leitor, versão e viewport.

### 7.3 Roteiro

| # | Fluxo | Passos | Resultado esperado |
| --- | --- | --- | --- |
| 1 | Skip link da landing | Abra `/` e pressione `Tab`; pressione `Enter` | O link “Pular para o conteúdo” aparece com foco visível; o foco vai para o conteúdo principal |
| 2 | Landmarks e headings | Percorra a página com o rotor ou com `H`/`D` | Header, navegação, main e footer são identificáveis; headings seguem hierarquia coerente |
| 3 | Menu mobile da landing | Em viewport de 390 px, foque “Abrir menu”, pressione `Enter`; depois `Escape` | O botão anuncia expandido; o foco vai para o primeiro link; `Escape` fecha e devolve o foco ao botão |
| 4 | Login | Em `/entrar`, percorra com `Tab` | E-mail, senha, mostrar/ocultar senha, entrar, demo, recuperar e criar conta são alcançáveis; labels e dicas são anunciados |
| 5 | Erro de login | Envie e-mail válido e senha incorreta | O alerta “E-mail ou senha incorretos.” é anunciado; os campos são marcados como inválidos e continuam editáveis |
| 6 | Login demo por teclado | Foque “Entrar com conta de demonstração” e pressione `Enter` | O painel abre com o heading da Marina e os dados são anunciados em ordem útil |
| 7 | Skip link do painel | Em `/app`, pressione `Tab` e `Enter` no skip link | O foco vai para `#app-content`; a navegação lateral não é repetida a cada página |
| 8 | Menu lateral | Em 390 px, abra “Abrir menu” | O diálogo “Navegação da área do aluno” é anunciado; o foco começa em “Fechar menu”; `Tab` circula apenas no menu; `Escape` fecha e devolve o foco |
| 9 | Notificações | Foque o sino e pressione `Enter`; depois `Escape` | O botão anuncia a quantidade de não lidas; a região “Notificações” recebe foco; itens não lidos anunciam “Não lida.”; `Escape` devolve o foco ao sino |
| 10 | Troca de rota | Abra “Trilhas” pelo menu lateral | A rota muda, o foco vai para o conteúdo principal e o heading da página é anunciado |
| 11 | Ranking | Abra `/app/ranking` e percorra a tabela | Cabeçalhos de coluna são associados às células; a região rolável é alcançável por `Tab` e permite rolagem por teclado |
| 12 | Perfil | Alterne os switches, salve um nome inválido e abra a confirmação de reset | Switches anunciam estado; o alerta de nome é anunciado e associado ao campo; a confirmação é anunciada como alerta e os botões são alcançáveis |
| 13 | Prática | Abra `/app/praticar/fund-01`, foque o exercício e digite o texto | O campo anuncia o texto do exercício; ao concluir, o heading “Boa, Marina.” recebe foco e o resultado é anunciado |
| 14 | Movimento reduzido | Ative “Reduzir movimento” no sistema e recarregue `/` e `/app` | Marquee, reveals e animações de entrada não se movem; a rolagem é imediata |
| 15 | Zoom e reflow | Aplique 200% e 400% de zoom em `/`, `/entrar`, `/app` e `/app/perfil` | O conteúdo continua legível e sem rolagem horizontal, exceto a região tabular do ranking |
| 16 | Logout e toast | Saia pelo menu e observe o toast | O toast é anunciado pela região `role="status"`; a sessão termina em `/entrar` |

### 7.4 Registro da execução

A execução real com leitor de tela **ainda não foi realizada**. Preencha uma linha por combinação testada:

| Data | Leitor e versão | Navegador e sistema | Viewport | Resultado | Observações |
| --- | --- | --- | --- | --- | --- |
| Pendente | NVDA — versão a registrar | Chrome/Edge — Windows | 1280 × 900 | A executar | Roteiro pronto; validação por teclado e árvore de acessibilidade já feita |
| Pendente | VoiceOver — versão a registrar | Safari — macOS | 1280 × 900 | A executar | Roteiro pronto |
| Pendente | NVDA — versão a registrar | Chrome — Windows | 390 × 844 | A executar | Menu lateral, notificações e formulários |
| Pendente | VoiceOver — versão a registrar | Safari — macOS | 390 × 844 | A executar | Menu lateral, notificações e formulários |

Registre como falha qualquer anúncio ausente, fora de ordem, repetido ou que não corresponda ao texto visível. Abra um issue com: fluxo, passo, leitor, navegador, versão, gravação do console de fala e comportamento esperado.

---

## 8. Validações realizadas

| Verificação | Comando | Resultado |
| --- | --- | --- |
| Backend | `mvn -B test` | 24/24 testes, 34,3 s |
| Componentes | `npm run test` | 46/46 testes, 15,2 s |
| Lint | `npm run lint` | Sem erros ou avisos |
| Formatação | `npm run format:check` | Todos os arquivos formatados |
| Build | `npm run build` | Build de produção gerado |
| E2E completo | `npm run test:e2e` | 23/23 testes, 3,3 min (11 fluxos + 12 acessibilidade) |
| Acessibilidade isolada | `npm run test:a11y` | 12/12 testes, 2,7 min |
| Workflow | `actionlint` | Sem erros |
| YAML | `npx yaml-lint .github/workflows/ci.yml` | Válido |
| CI remota | GitHub Actions | O workflow anterior executou no commit `6503678` e o job de E2E falhou; o workflow desta entrega ainda não foi executado |

A varredura axe não encontrou violações `critical` ou `serious` nas 33 execuções. Os avisos `moderate` e `minor` ficam registrados no log e no relatório anexado.

---

## 9. Limitações e pendências

- **Leitor de tela real:** NVDA e VoiceOver não foram executados neste ambiente. O roteiro está pronto, mas a execução humana é pendente.
- **Cobertura do axe:** a ferramenta detecta apenas parte das barreiras. Ela não substitui teste com pessoas, revisão de conteúdo ou avaliação de compreensão.
- **Navegadores:** a automação usa Chromium. Firefox, WebKit e Safari não são cobertos pela suíte.
- **Dispositivos:** desktop e mobile são emulados por viewport, não em aparelhos reais.
- **Certificação:** a entrega não certifica conformidade WCAG. O alvo é o nível AA para as rotas cobertas.
- **Gate:** apenas `critical` e `serious` bloqueiam. Violações menores não impedem o merge, mas devem ser corrigidas.
- **CI remota:** o workflow foi validado com `actionlint` e `yaml-lint`, mas ainda não teve uma execução remota verde com o job de acessibilidade.
- **Ambiente:** a suíte depende de PostgreSQL, JDK 21, Maven e Chromium; ela não roda em um contêiner isolado sem esses serviços.

---

## 10. Critérios de aceite

- [x] Axe não reporta violações críticas ou sérias nas rotas principais.
- [x] Os fluxos principais são concluídos apenas com teclado.
- [x] Foco, labels, mensagens de erro e contraste são verificados.
- [ ] O roteiro manual está documentado e foi executado.
- [x] A CI bloqueia regressões críticas de acessibilidade.

O critério de execução manual permanece aberto até que uma pessoa execute o roteiro com NVDA ou VoiceOver e registre o resultado. A CI remota também depende da primeira execução verde do workflow atual.

---

## 11. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `frontend/e2e/accessibility.spec.js` | 12 testes de axe, teclado, erros e movimento reduzido |
| `frontend/playwright.config.js` | Projetos `chromium` e `accessibility` |
| `frontend/package.json` | Scripts `test:e2e`, `test:e2e:flows` e `test:a11y`; dependência `@axe-core/playwright` |
| `.github/workflows/ci.yml` | Job de acessibilidade e execução separada dos fluxos |
| `frontend/src/components/Logo.jsx` | Nome acessível do logo |
| `frontend/src/components/Navbar.jsx` | Foco do menu mobile da landing |
| `frontend/src/components/app/AppLayout.jsx` | Foco de rota, armadilha, `inert` e restauração do menu lateral |
| `frontend/src/components/app/Sidebar.jsx` | Diálogo do menu lateral |
| `frontend/src/components/app/Topbar.jsx` | Menu, painel de notificações e foco |
| `frontend/src/components/app/NotificationItem.jsx` | Estado “não lida” acessível |
| `frontend/src/pages/app/RankingPage.jsx` | Região rolável do ranking |
| `frontend/src/pages/auth/LoginPage.jsx` | Erros associados ao formulário |
| `frontend/src/pages/auth/SignupPage.jsx` | Erros de senha, termos e campos |
| `frontend/src/pages/auth/ForgotPasswordPage.jsx` | Erro de recuperação de senha |
| `frontend/src/pages/app/ProfilePage.jsx` | Erro de perfil e confirmação |
| `frontend/src/pages/PracticePage.jsx` | Foco no resultado da prática |
| `frontend/src/styles/global.css` | Skip links e foco dos destinos |
| `frontend/src/styles/app.css` | Contraste, alvos, foco e menu lateral |
| `CONTRIBUTING.md` | Fluxo de validação e checks da CI |
| `README.md` | Visão do produto e estado atual |

---

## 12. Próximos passos

1. Executar o roteiro com NVDA e VoiceOver e preencher a tabela de registro.
2. Publicar o repositório, executar a CI remota e ativar a proteção da `main` com os quatro checks.
3. Corrigir avisos não bloqueantes conforme prioridade de produto.
4. Iniciar a Entrega 06 somente quando solicitada.
