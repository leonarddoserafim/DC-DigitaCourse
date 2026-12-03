# Roteiro de arguição — DigitaCourse

| Campo | Valor |
| --- | --- |
| **Evento** | Avaliação de projeto — Fatec Praia Grande |
| **Formato** | Deck 16:9 + demo local + PDF de contingência |
| **Duração alvo** | 12 a 15 minutos de fala + 5 a 10 minutos de arguição |
| **Idioma** | Português do Brasil |
| **Conta demo** | `marina@digitacourse.com` / `demo1234` |

> **Regra de ouro:** cada slide responde a uma pergunta. Se a banca interromper, responda em uma frase, conecte com a evidência e volte ao fio da apresentação.

> **Nota de escopo:** as falas abaixo acompanham o deck gerado em 02/12/2026, que retrata o projeto até a Entrega 05. As Entregas 06 a 11 já estão concluídas localmente — OpenAPI, sessão revogável, rate limiting, verificação de e-mail, LGPD e perfis de produção — e estão documentadas no [roadmap de entregas](../entregas/README.md). Se a banca perguntar pelo estado atual, cite essa evolução sem atribuí-la aos slides.

---

## 1. Mapa dos cinco critérios

| Critério | O que a banca procura | Onde aparece no deck | Evidência para citar |
| --- | --- | --- | --- |
| **Documentação e Modelagem** | Requisitos, MER, casos de uso e rastreabilidade | Slides 5, 6 e 7 | 8 requisitos funcionais; 8 tabelas; 12 endpoints; documentos por etapa |
| **Arquitetura e Stack** | Justificativa técnica e diagrama coerente | Slides 8, 9 e 10 | React + Spring Boot + PostgreSQL; camadas; Flyway; JWT; custos assumidos |
| **PoC full-stack** | Interface + API + banco real, sem mock | Slides 11 e 12 + demo | Login real, catálogo no PostgreSQL, tentativas persistidas, snapshot da conta |
| **Domínio Técnico** | Arguição, postura e consciência dos limites | Todos, em especial 10 e 17 | Decisões com custo; 4 dívidas técnicas com impacto e próximo passo |
| **Gestão e Versionamento** | README, organização e histórico Git | Slide 14 | README, CONTRIBUTING, docs por etapa, 4 jobs de CI, Conventional Commits a partir da Entrega 02 |

**Narrativa:** ideia (slides 1–4) → técnico (5–10) → realizado e próximos passos (11–18). Se o tempo apertar, os slides 15 e 16 podem ser resumidos em uma frase cada.

---

## 2. Roteiro por slide

### Slide 1 — Capa (30 s)

**Fala:**
“Boa noite. O DigitaCourse nasceu de uma observação simples: muita gente sabe que precisa digitar melhor, mas não sabe o que treinar amanhã. A proposta é transformar prática de digitação em uma jornada guiada, com feedback em tempo real e progresso que a pessoa consegue enxergar. O projeto é acadêmico, da Fatec Praia Grande, e hoje é uma aplicação full-stack com React, Spring Boot e PostgreSQL.”

**Gancho:** “Vou mostrar primeiro a ideia, depois as decisões técnicas e, no fim, o que está pronto e o que vem depois.”

---

### Slide 2 — A ideia (1 min)

**Fala:**
“O problema não é falta de conteúdo. É falta de direção. O iniciante não sabe qual tecla treinar, em que ordem avançar e como corrigir o erro enquanto digita. O feedback chega tarde, e o progresso fica invisível. Por isso o produto foi desenhado a partir da jornada — escolher trilha, praticar, receber feedback e acompanhar evolução — e não a partir de uma lista de exercícios.”

**Se perguntarem “qual o diferencial?”:** “Feedback no gesto, não no fim: próxima tecla, erro, WPM e precisão durante a prática, com o resultado persistido para a evolução.”

---

### Slide 3 — O produto em uma jornada (1 min)

**Fala:**
“Na prática, o aluno escolhe uma das três trilhas, pratica uma lição curta e recebe o resultado com XP, bônus de precisão e a próxima lição recomendada. O painel reúne meta diária, sequência, histórico e gráficos. O catálogo tem 3 trilhas, 6 módulos e 12 lições — e tudo isso vem do PostgreSQL, não de um arquivo fixo no front-end.”

**Se perguntarem “isso já funciona?”:** “Sim. A tela ao lado é uma captura real da conta de demonstração, com dados persistidos.”

---

### Slide 4 — Personas e escopo (45 s)

**Fala:**
“Temos dois atores: o visitante, que conhece a proposta, cria conta e entra; e o aluno, que percorre a jornada autenticada. Fora desta fase ficam, de propósito, a área administrativa, o envio real de e-mail, o ranking com anti-fraude e o deploy público. Isso não é esquecimento: é uma decisão de escopo para manter a PoC honesta e reduzir risco. O roadmap 06–20 endereça cada lacuna.”

**Se perguntarem “por que não fizeram admin?”:** “Porque administração sem RBAC e auditoria seria uma porta aberta. A Entrega 16 trata exatamente disso antes de criar a tela.”

---

### Slide 5 — Requisitos (1 min)

**Fala:**
“Oito requisitos funcionais organizam o produto: autenticação, catálogo, prática, registro de tentativas, progresso, desafios, ranking/notificações e perfil. Cada requisito tem rastro em caso de uso, endpoint e camada de teste. Os não funcionais também são explícitos: BCrypt e JWT, acessibilidade AA nas rotas cobertas, responsividade, persistência real, testabilidade e interface em pt-BR.”

**Se perguntarem “onde estão os requisitos?”:** “No README e nos documentos de etapa; o deck mostra a versão condensada.”

---

### Slide 6 — Casos de uso (45 s)

**Fala:**
“O diagrama separa as fronteiras: o visitante explora a landing e cria conta ou entra; o aluno escolhe trilha, pratica, acompanha evolução, consulta ranking, gerencia notificações e ajusta o perfil. A prática termina em uma tentativa persistida — é isso que conecta a interface ao banco e gera progresso, XP, sequência e histórico.”

**Se perguntarem “por que registrar tentativa não aparece como caso de uso?”:** “Porque é um comportamento interno do sistema, não uma escolha do ator. O ator pratica; o sistema registra a tentativa como consequência.”

---

### Slide 7 — MER (1 min 15 s)

**Fala:**
“O modelo tem oito tabelas de domínio, separadas em três grupos: identidade (`users`, `user_preferences`, `notifications`), catálogo (`courses`, `course_modules`, `lessons`) e histórico (`attempts`, `completed_lessons`). As relações principais são um usuário para uma preferência, um usuário para muitas tentativas, conclusões e notificações; um curso para muitos módulos; um módulo para muitas lições; e uma lição para muitas tentativas e conclusões.”

“A integridade não fica só na aplicação: há chaves estrangeiras, `unique` em e-mail e em `(user_id, lesson_id)`, `check` em meta diária, WPM e precisão, e `on delete cascade` para não deixar órfãos. O schema é versionado com Flyway e o Hibernate só valida.”

**Se perguntarem “por que `completed_lessons` separado de `attempts`?”:** “Tentativa é evento; conclusão é estado. A tentativa guarda métricas de cada execução; a conclusão garante que a lição foi vencida uma única vez, sem duplicar XP.”

---

### Slide 8 — Arquitetura (1 min 15 s)

**Fala:**
“A arquitetura tem três camadas. O navegador React fala HTTP/JSON com a API e envia `Authorization: Bearer <JWT>`. A API Spring Boot concentra segurança, validação, regras e persistência, em controllers, services e repositories. O PostgreSQL guarda o estado que sobrevive ao reload, com schema versionado por Flyway.”

“O fluxo é simples de defender: o cliente não acessa o banco; a API é a única porta; o banco é a fonte da verdade. Em volta disso, quatro jobs de CI cobrem backend, front-end, E2E e acessibilidade.”

**Se perguntarem “por que não server-side rendering?”:** “O produto é uma aplicação autenticada, com interação intensa no cliente. SPA resolve bem; o custo é o fallback de servidor no deploy, que está assumido.”

---

### Slide 9 — Stack e justificativas (1 min)

**Fala:**
“Cada escolha tem um motivo e um custo. React + Vite dá componentização e feedback rápido; o custo é o fallback de SPA. CSS puro com tokens preserva a identidade e reduz dependências; o custo é mais disciplina manual. Spring Boot traz camadas explícitas, segurança e um ecossistema maduro de testes; o custo é mais cerimônia. PostgreSQL + Flyway dá constraints fortes e schema reproduzível; o custo é operar banco e migração.”

“JWT + BCrypt resolve sessão stateless e hash de senha; o custo é a dívida do token no `localStorage`, já endereçada na Entrega 07. E Vitest + Playwright + axe cobre componentes, fluxos e acessibilidade; o custo é o ambiente de E2E.”

**Se perguntarem “por que não Node no back-end?”:** “Java 21 + Spring Boot foi escolhido pela maturidade em camadas, segurança e testes de integração. Não é a única opção; é a que o projeto consegue sustentar e defender.”

---

### Slide 10 — Decisões de engenharia (45 s)

**Fala:**
“Quatro decisões sustentam a PoC. Primeiro, Flyway é a fonte da verdade: o schema nasce de migração, o Hibernate valida. Segundo, JWT stateless + BCrypt: login devolve token assinado e snapshot; a senha nunca volta. Terceiro, snapshot da conta: uma resposta consistente reúne conta, preferências, tentativas, conclusões e notificações. Quarto, métricas derivadas no cliente: o servidor guarda fatos; o cliente calcula WPM, sequência, conquistas e visões.”

**Se perguntarem “isso escala?”:** “Para o volume da PoC, sim. O crescimento do snapshot está previsto na Entrega 15, com histórico paginado e consultas mais específicas.”

---

### Slide 11 — PoC: uma requisição real (1 min)

**Fala:**
“Aqui está a prova de que não há mock no caminho. O navegador envia e-mail e senha para `POST /api/auth/login`. A API busca o usuário no PostgreSQL, compara o hash com BCrypt, assina o JWT e devolve o snapshot. Nas chamadas seguintes, o filtro valida a assinatura e a API lê o estado persistido. Se o token expirar, a resposta é 401 e o cliente limpa a sessão.”

**Se perguntarem “posso ver o banco?”:** “Sim.” Abra o `psql` e rode `select count(*) from courses;`, `select count(*) from lessons;` e `select email from users;`.

---

### Slide 12 — PoC: evidências (45 s)

**Fala:**
“Estas são telas reais da conta de demonstração: painel, prática e progresso. Os números que importam: 8 tabelas, 12 endpoints, 3 trilhas, 6 módulos, 12 lições, 24 testes de API e 23 E2E. A conta demo permite repetir a jornada inteira sem montar dados à mão.”

**Se perguntarem “os dados são fixos?”:** “O catálogo é seedado por migração; as tentativas, conclusões e notificações são geradas pelo uso e ficam no PostgreSQL. A demo pode ser restaurada ao estado original.”

---

### Slide 13 — Qualidade e acessibilidade (1 min)

**Fala:**
“A qualidade está em três camadas: 24 testes de API com PostgreSQL real, 46 testes de componente com Vitest e React Testing Library, e 23 E2E com Playwright — 11 fluxos e 12 testes de acessibilidade. A auditoria axe cobre 15 rotas em desktop e mobile, com 33 varreduras. O gate bloqueia violações `critical` e `serious`; `moderate` e `minor` ficam visíveis no relatório.”

“A parte humana é honesta: o roteiro com NVDA/VoiceOver está documentado, mas a execução ainda é uma validação pendente.”

**Se perguntarem “o site é 100% acessível?”:** “Não afirmo isso. As rotas cobertas passam no axe sem violações bloqueantes; a validação com leitor de tela real ainda precisa ser executada.”

---

### Slide 14 — Gestão e versionamento (45 s)

**Fala:**
“O projeto se explica antes da arguição. O README diz o que é, o que faz, a stack, como rodar, o que já existe e o que ainda não existe. A documentação por etapa e por entrega registra decisões, critérios de aceite e limitações. O CONTRIBUTING define branches, Conventional Commits, PR e os quatro checks de CI.”

“O histórico tem uma melhoria assumida: os primeiros commits usam mensagens genéricas, como `new`. A partir da Entrega 02, o guia adota Conventional Commits e revisão por PR. A proteção da `main` ainda precisa ser ativada no GitHub.”

**Se perguntarem “por que os commits antigos são ruins?”:** “Porque a fase inicial não tinha um guia de contribuição. O processo foi corrigido e documentado; não vou reescrever o histórico para parecer melhor do que foi.”

---

### Slide 15 — O que foi feito (30 s)

**Fala:**
“A evolução foi incremental: landing page em 19/11, área do aluno e API com banco em 20 e 21/11, testes de integração em 23/11, CI e lint em 24 e 25/11, e testes de componente, E2E e acessibilidade entre 26 e 30/11. Cada etapa deixou documento e critério de aceite.”

---

### Slide 16 — Próximos passos (45 s)

**Fala:**
“O roadmap tem 20 entregas; cinco estão concluídas. A prioridade é por risco: primeiro segurança e identidade — OpenAPI, sessão revogável, rate limiting, e-mail real, LGPD e proteção da demo. Depois operação — logs, empacotamento, backup. Por último, produto e administração — histórico paginado, RBAC, ranking real e notificações.”

**Se perguntarem “qual a próxima?”:** “A 06, contrato OpenAPI e documentação viva, porque destrava integração e reduz ambiguidade antes de mexer em sessão e segurança.”

---

### Slide 17 — Limites e postura (45 s)

**Fala:**
“A PoC é deliberadamente incompleta, e os limites estão explícitos. JWT no `localStorage`, sem refresh nem revogação: um token vazado vale até expirar. Restauração da demo pública: precisa ser restrita por ambiente. Ranking calculado no cliente: coerente para a demo, mas sem anti-fraude. E não há deploy público: o produto roda localmente com PostgreSQL, JDK e Maven.”

“Cada limite tem impacto e próximo passo no roadmap. Não escondo dívida atrás da demo.”

---

### Slide 18 — Fechamento (30 s)

**Fala:**
“O DigitaCourse saiu da ideia e chegou a uma aplicação full-stack com banco real, autenticação, testes e documentação. O próximo passo é endurecer o que já existe, com a mesma clareza de escopo. Obrigado. Estou à disposição para perguntas.”

---

## 3. Perguntas e respostas

### Produto e escopo

**“Qual é o público-alvo?”**
Iniciantes e pessoas que querem recuperar fluência, com foco em prática curta e diária. O produto não é um curso de informática; é um treinador de digitação com jornada.

**“Por que três trilhas?”**
Progressão clara: fundamentos, dia a dia e fluência. Cada trilha tem dois módulos e quatro lições, totalizando 12 lições. É escopo suficiente para provar a jornada sem inflar o catálogo.

**“O que fica fora e por quê?”**
Admin, e-mail real, ranking confiável e deploy público. São riscos de segurança ou operação que exigem fundação antes: RBAC, verificação de e-mail, anti-fraude e pipeline. O roadmap 06–20 trata cada um.

**“Qual o diferencial em relação a outros sites de digitação?”**
Feedback durante o gesto e progressão guiada com persistência: próxima tecla, erro, WPM e precisão em tempo real; resultado com XP e próxima lição; histórico e sequência no painel.

### Documentação e modelagem

**“Onde estão os requisitos?”**
No README e nos documentos de etapa. O deck condensa em 8 requisitos funcionais e 6 não funcionais, com rastreabilidade para casos de uso, endpoints e testes.

**“Por que 8 tabelas?”**
Porque o domínio tem três áreas com ciclos de vida diferentes: identidade, catálogo e histórico. Separar `attempts` de `completed_lessons` evita misturar evento com estado; separar `user_preferences` evita inflar `users` com preferências.

**“Como garantem integridade?”**
Chaves estrangeiras em todas as relações, `unique` em e-mail e em `(user_id, lesson_id)`, `check` em meta, WPM e precisão, e `on delete cascade`. O schema é versionado; o Hibernate não altera tabelas.

**“O que acontece se apagar um usuário?”**
As preferências, tentativas, conclusões e notificações dele são removidas em cascata. Isso está modelado e coberto por testes de integração.

### Arquitetura e stack

**“Por que Spring Boot?”**
Camadas explícitas, validação declarativa, segurança madura, JPA e um ecossistema forte de testes de integração. O custo é mais cerimônia; para o tamanho do projeto, compensa.

**“Por que não um back-end Node?”**
Seria viável. A escolha por Java 21 + Spring Boot foi feita pela maturidade em segurança e testes e pela familiaridade do time. Não trato como única resposta correta.

**“Por que CSS puro e não Tailwind?”**
Controle total da identidade visual, menos dependências e fontes self-hosted. O custo é disciplina manual de consistência, mitigada por tokens e revisão.

**“Por que SPA?”**
A aplicação é autenticada e interativa; o cliente precisa de estado rico e feedback imediato. O custo é o fallback de servidor no deploy, já registrado.

**“Como o front-end fala com a API?”**
`fetch` com JSON e `Authorization: Bearer <JWT>`. Em desenvolvimento, o Vite faz proxy de `/api`. Em 401, o token é limpo e a sessão é encerrada.

**“O que é o snapshot da conta?”**
O login devolve `{ token, account }`; `GET /api/me` devolve o mesmo retrato da conta: preferências, tentativas, conclusões e notificações. Reduz idas ao servidor e mantém a UI consistente; o custo é o payload crescer com o histórico.

### Segurança

**“Como as senhas são armazenadas?”**
Hash BCrypt, nunca texto puro. O login compara o hash e devolve um JWT assinado; a senha não aparece na resposta.

**“JWT no localStorage é seguro?”**
Não é a opção mais forte. É uma dívida conhecida: token de longa duração, sem refresh nem revogação. A Entrega 07 propõe expiração curta, rotação e cookie `HttpOnly`.

**“O que falta para produção?”**
Sessão revogável, rate limiting, verificação de e-mail, recuperação real de senha, LGPD, logs, backup, deploy com HTTPS e proteção da demo. Está no roadmap, não escondido.

**“A demo pública é um risco?”**
Sim. O endpoint de restauração é um atalho de desenvolvimento. Precisa ser restrito por ambiente ou removido em produção; a Entrega 11 cobre isso.

### Qualidade e acessibilidade

**“Os testes usam mock?”**
Os testes de API usam PostgreSQL real e banco dedicado; os E2E usam API e banco reais, com Chromium. Testes de componente usam jsdom, sem banco.

**“Quantos testes existem?”**
24 de API, 46 de componente e 23 E2E — 11 fluxos e 12 de acessibilidade. A auditoria axe soma 33 varreduras em 15 rotas.

**“O que o axe não cobre?”**
Ele não substitui teste com leitor de tela nem validação humana de fluxo. O roteiro com NVDA/VoiceOver está documentado; a execução é pendente.

**“Como garantem que o banco de teste não afeta o de desenvolvimento?”**
A suíte usa `digitacourse_test`; o E2E usa `digitacourse_e2e`, recriado e limpo. A conta demo é restaurada antes e depois dos testes.

**“O CI está verde?”**
Localmente, sim. Antes da banca, confirme a última execução no GitHub. Se houver falha remota, assuma com transparência: “a execução no commit X falhou no job de E2E; localmente a suíte passa; o próximo passo é estabilizar o ambiente da CI”.

### Gestão e versionamento

**“Por que os commits antigos são genéricos?”**
Fase inicial sem guia de contribuição. A partir da Entrega 02, o projeto adota Conventional Commits, branches curtas e PR. O histórico não foi reescrito.

**“A `main` está protegida?”**
Ainda não. É uma pendência operacional no GitHub; o fluxo e os quatro checks estão documentados no CONTRIBUTING.

**“O README está atualizado?”**
Sim: visão do produto, stack, estado atual, como rodar, testes, estrutura e limitações. Os documentos de etapa e entrega complementam.

### Demo e operação

**“Como rodo o projeto?”**
PostgreSQL 17 em `127.0.0.1:5432`, JDK 21, Maven, Node 22. Backend com `mvn spring-boot:run`; front-end com `npm ci` e `npm run dev`. O README tem o passo a passo.

**“O que acontece se a API cair?”**
O front-end mostra erro de conexão; a sessão não é inventada. A demo precisa dos três processos: PostgreSQL, API e Vite.

**“Dá para provar que o dado está no banco?”**
Sim. Rode no `psql` do banco `digitacourse`: `select count(*) from courses;`, `select count(*) from lessons;`, `select email from users;`. Os números batem com a tela.

---

## 4. Números para decorar

| Número | Contexto |
| --- | --- |
| **8** | Tabelas de domínio (+ `flyway_schema_history`) |
| **12** | Endpoints principais da API |
| **3 / 6 / 12** | Trilhas / módulos / lições no catálogo |
| **24** | Testes de integração da API |
| **46** | Testes de componente (Vitest + RTL) |
| **23** | E2E: 11 fluxos + 12 acessibilidade |
| **33** | Varreduras axe em 15 rotas |
| **4** | Jobs de CI: backend, front-end, E2E, acessibilidade |
| **15** | Rotas do React Router |
| **20** | Entregas do roadmap; 5 concluídas |
| **22** | Commits no histórico local (no momento da preparação) |

**Frase para resumir:** “Oito tabelas, doze endpoints, três camadas de teste e uma dívida técnica documentada — não escondida.”

---

## 5. Demonstração ao vivo (3 minutos)

### Preparação

1. PostgreSQL em `127.0.0.1:5432`.
2. Backend em `http://127.0.0.1:8080/api`.
3. Front-end em `http://127.0.0.1:5173`.
4. Conta demo restaurada.

### Roteiro

1. Abra `/entrar` e clique em **Entrar com conta de demonstração**.
2. Mostre o painel: próxima lição, meta diária, sequência, estatísticas e gráfico.
3. Abra **Trilhas** e mostre as 3 trilhas, 6 módulos e 12 lições.
4. Abra uma lição, digite algumas palavras e mostre próxima tecla, erros, WPM e precisão.
5. Conclua e mostre resultado, XP e próxima lição.
6. Abra **Progresso** e mostre histórico e gráfico.
7. Abra **Perfil** e mostre meta e preferências.
8. Volte ao terminal e prove o banco com `psql`.
9. Encerre com `GET /api/health` no navegador: `{"status":"ok","database":"postgresql","service":"digitacourse-api"}`.

### Frases de transição

- “A tela não é estática: o dado acabou de ser gravado.”
- “Se eu recarregar, o progresso continua.”
- “Esse é o mesmo PostgreSQL que a API consulta; não há mock.”

---

## 6. Plano B

| Falha | Ação |
| --- | --- |
| Projetor sem HDMI | PDF no notebook + cabo alternativo |
| Front-end não sobe | PDF e prévias; explicar a arquitetura pelos slides 8 e 11 |
| API ou banco fora | PDF; assumir a falha e mostrar o `health` como diagnóstico |
| Internet indisponível | Tudo é local: fontes, imagens, deck e PDF |
| Tempo curto | Pular 15 e 16; manter 7, 8, 11, 13, 14 e 17 |
| Pergunta difícil | “Não tenho essa resposta agora; o dado está em tal documento” — e registrar |

**Nunca faça:** inventar número, prometer funcionalidade que não existe ou dizer que a acessibilidade está 100% validada.

---

## 7. Checklist pré-apresentação

### Na véspera

- [ ] Commitar e enviar `docs/apresentacao/` para o repositório.
- [ ] Conferir a última execução da CI no GitHub.
- [ ] Se possível, ativar a proteção da `main`.
- [ ] Rodar `node docs/apresentacao/gerar-pdf.mjs --preview` e conferir o PDF.
- [ ] Testar a demo inteira: login, prática, resultado, progresso, perfil, logout.
- [ ] Restaurar a conta demo.
- [ ] Separar o PDF em pendrive ou nuvem.

### Uma hora antes

- [ ] Subir PostgreSQL, backend e front-end.
- [ ] Abrir o deck em tela cheia e testar as setas.
- [ ] Desligar notificações e atualizações do sistema.
- [ ] Fechar abas e aplicativos pesados.
- [ ] Colocar o notebook no carregador.
- [ ] Abrir o roteiro em outra janela ou no celular.

### Cinco minutos antes

- [ ] Testar o projetor e o som (se houver vídeo).
- [ ] Ajustar o zoom do navegador para 100%.
- [ ] Confirmar que o PDF abre.
- [ ] Respirar. A primeira frase está decorada.

---

## 8. Postura na arguição

**Funciona bem:**
- “Essa é uma limitação conhecida; o próximo passo está na Entrega X.”
- “Localmente passa; a execução remota ainda precisa ser confirmada.”
- “Não implementei admin porque RBAC e auditoria veem antes.”
- “O dado está no PostgreSQL; posso mostrar a consulta.”
- “A PoC é deliberadamente incompleta.”

**Evite:**
- “Está 100% pronto.”
- “O ranking é real.”
- “O e-mail funciona.”
- “A acessibilidade está totalmente validada.”
- “O deploy está feito.”
- “Foi fácil” ou “foi tudo planejado” — o processo teve correções.

---

## 9. Referências rápidas

- `README.md` — visão, stack, execução e estado atual.
- `CONTRIBUTING.md` — branches, commits, PR e CI.
- `docs/etapas/etapa-01-pagina-inicial.md` — landing page.
- `docs/etapas/etapa-02-area-do-aluno.md` — área do aluno.
- `docs/etapas/etapa-03-banco-de-dados.md` — arquitetura, schema, endpoints e limites.
- `docs/entregas/README.md` — roadmap das 20 entregas.
- `docs/entregas/entrega-01-testes-de-integracao.md` — testes de API.
- `docs/entregas/entrega-02-git-ci.md` — Git e CI.
- `docs/entregas/entrega-03-lint.md` — lint e formatação.
- `docs/entregas/entrega-04-testes.md` — componentes e E2E.
- `docs/entregas/entrega-05-acessibilidade.md` — acessibilidade e roteiro manual.
- `docs/apresentacao/index.html` — deck navegável.
- `docs/apresentacao/digitacourse-apresentacao.pdf` — PDF de contingência.
