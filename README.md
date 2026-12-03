# DigitaCourse

Plataforma de treinamento de digitação criada para transformar velocidade e precisão em confiança no dia a dia. O projeto é acadêmico, desenvolvido na Fatec Praia Grande (Baixada Santista/SP), e tem interface em português do Brasil.

O projeto está na Etapa 03 e tem as Entregas 01 a 11 do roadmap de evolução concluídas localmente.

![Página inicial do DigitaCourse](docs/assets/etapa-01/desktop.jpg)

![Painel do aluno](docs/assets/etapa-03/03-dashboard.png)

## O que o projeto faz

O DigitaCourse organiza a prática de digitação em uma jornada guiada. O aluno escolhe uma trilha, pratica lições curtas e acompanha a evolução a cada tentativa.

- **Aprende com trilhas:** o catálogo é dividido em três níveis, com módulos e lições que apresentam novas teclas e textos do dia a dia.
- **Pratica com feedback imediato:** durante o exercício, a interface mostra a próxima tecla, o progresso, os erros, a velocidade em WPM e a precisão em tempo real.
- **Acompanha a evolução:** o painel reúne a próxima lição, a meta diária, a sequência de dias ativos, o histórico de tentativas e gráficos de desempenho.
- **Mantém o ritmo:** desafios, conquistas, ranking e notificações ajudam a celebrar avanços e a voltar para a próxima prática.
- **Personaliza a conta:** o aluno ajusta o nome, a meta diária, a presença no ranking e as preferências de avisos.
- **Cuida da segurança:** confirma o e-mail, redefine a senha por link, encerra sessões, troca o e-mail, exporta os próprios dados e exclui a conta.
- **Usa com acessibilidade:** as rotas principais funcionam por teclado, têm foco visível, contraste adequado, mensagens de erro associadas aos campos e respeitam a preferência por movimento reduzido.

## Tecnologias

### Front-end

- React 18 com Vite 8;
- React Router 7;
- CSS responsivo com identidade visual própria;
- Fontes variáveis Inter, Sora e JetBrains Mono;
- Vitest, React Testing Library e jsdom;
- Playwright e axe-core para testes E2E e auditoria de acessibilidade;
- ESLint 9 e Prettier.

### Back-end e dados

- Java 21 e Spring Boot 3.4.5;
- Spring Web, Spring Data JPA, Spring Security e Bean Validation;
- PostgreSQL 17 com migrações Flyway;
- autenticação JWT com JJWT 0.12.6 e senhas BCrypt;
- access token curto, refresh rotativo, sessões revogáveis e rate limiting;
- springdoc-openapi 2.8.9 e contrato OpenAPI 3.1;
- envio de e-mail em modo `log` ou SMTP;
- JUnit 5, Spring Boot Test, MockMvc e AssertJ;
- Maven 3.9+.

### Automação

- Git e Conventional Commits;
- GitHub Actions com jobs de backend, front-end, E2E e acessibilidade.

## O que já tem

- Landing page pública, responsiva e em pt-BR.
- Cadastro, login, sessão real com JWT e senhas BCrypt.
- Conta de demonstração com três trilhas, doze lições, progresso, tentativas e notificações persistidos.
- Catálogo de trilhas, módulos e lições armazenado no PostgreSQL e servido pela API.
- Painel do aluno com próxima lição, meta diária, estatísticas e resumo da conta.
- Trilhas, detalhes da trilha e prática de lições com feedback em tempo real.
- Resultado da prática com WPM, precisão, tempo, XP, bônus e novo recorde.
- Histórico de tentativas, gráficos de evolução, desafios e conquistas.
- Ranking com períodos e preferência de perfil público.
- Central de notificações com leitura individual e marcação de todas como lidas.
- Perfil com nome, meta diária, preferências, segurança, sessões, exportação e exclusão da conta.
- Verificação de e-mail, redefinição de senha e alteração de e-mail com confirmação.
- Página de privacidade e LGPD com consentimentos versionados.
- API Spring Boot em camadas, com Flyway, validação, CORS e tratamento centralizado de erros.
- Contrato OpenAPI navegável em desenvolvimento e publicado em [`docs/api/`](docs/api/README.md).
- 55 testes de integração da API com PostgreSQL real.
- 50 testes de componente e utilitários no front-end.
- 23 testes E2E com Playwright, incluindo 12 de acessibilidade.
- Auditoria axe-core nas rotas públicas e autenticadas em desktop e mobile.
- Revisão de teclado, foco visível, ordem de tabulação, menus, contraste, tamanhos de alvo e estados de erro.
- Suporte a `prefers-reduced-motion`.
- Roteiro manual de acessibilidade com NVDA ou VoiceOver.
- Gate de acessibilidade na CI para violações críticas e sérias.
- Lint, formatação e build verificados na CI.
- Documentação própria para cada entrega em `docs/entregas/`.

## O que ainda não tem

- Área administrativa de conteúdo ou de alunos.
- Observabilidade operacional com métricas, tracing e alertas.
- Backup, restauração e retenção automatizados.
- Paginação do histórico e resumo separado da conta.
- Papéis e autorização administrativa.
- Primeira execução remota verde da CI e proteção da branch `main`.
- Deploy público em um ambiente de produção.
- Execução real do roteiro com NVDA ou VoiceOver; o roteiro está documentado e a validação local foi feita com teclado e a árvore de acessibilidade do Chromium.
- Certificação WCAG completa.
- Testes com todos os leitores de tela e navegadores do mercado; a automação usa Chromium.
- Aplicativo mobile nativo.

## Apresentação

O material de avaliação está em [`docs/apresentacao/`](docs/apresentacao/README.md). Para apresentar em outra máquina, use o [PPTX](docs/apresentacao/digitacourse-apresentacao.pptx) ou o [PDF](docs/apresentacao/digitacourse-apresentacao.pdf); os dois são autônomos e não dependem das fontes ou da estrutura do repositório. O [deck HTML](docs/apresentacao/index.html) continua sendo a fonte editável.

## Hospedagem temporária

A receita para publicar front-end, API e PostgreSQL no plano free do Render está em [`docs/hospedagem.md`](docs/hospedagem.md). O `render.yaml` e o `backend/Dockerfile` já estão no repositório; o deploy depende de uma conta no Render e do push para o GitHub. O Blueprint usa o perfil `prod` e habilita a demo por opt-in explícito apenas para a avaliação acadêmica.
