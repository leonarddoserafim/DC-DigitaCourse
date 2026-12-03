# Documentação — DigitaCourse

Este diretório registra as entregas do projeto por etapa e a trilha de evolução posterior à Etapa 03: o que foi construído, por que cada decisão foi tomada, como validar e o que permanece fora de escopo.

## Etapas

| Etapa | Entrega | Status | Documento |
| --- | --- | --- | --- |
| 01 | Página inicial estática (landing page) | Concluída | [Etapa 01 — Página inicial](etapas/etapa-01-pagina-inicial.md) |
| 02 | Área do aluno com autenticação e dados simulados | Concluída | [Etapa 02 — Área do aluno](etapas/etapa-02-area-do-aluno.md) |
| 03 | Banco de dados, autenticação e persistência | Concluída | [Etapa 03 — Banco de dados](etapas/etapa-03-banco-de-dados.md) |

## Entregas de evolução

O plano pós-Etapa 03 está dividido em 20 entregas, com objetivo, escopo, dependências e critérios de aceite. Cada entrega implementada ganha um documento próprio.

| Entrega | Tema | Status | Documento |
| --- | --- | --- | --- |
| 01 | Testes de integração da API e banco de teste reproduzível | Concluída | [Entrega 01](entregas/entrega-01-testes-de-integracao.md) |
| 02 | Versionamento Git, higiene e pipeline de CI | Concluída localmente | [Entrega 02](entregas/entrega-02-git-ci.md) |
| 03 | Lint, formatação e análise estática do front-end | Concluída localmente | [Entrega 03](entregas/entrega-03-lint.md) |
| 04 | Testes de componentes e E2E dos fluxos críticos | Concluída localmente | [Entrega 04](entregas/entrega-04-testes.md) |
| 05 | Acessibilidade automatizada e revisão assistiva | Concluída localmente | [Entrega 05](entregas/entrega-05-acessibilidade.md) |
| 06 | Contrato OpenAPI e documentação viva da API | Concluída localmente | [Entrega 06](entregas/entrega-06-openapi.md) |
| 07 | Endurecimento de sessão e autenticação | Concluída localmente | [Entrega 07](entregas/entrega-07-sessao.md) |
| 08 | Rate limiting e proteção contra abuso | Concluída localmente | [Entrega 08](entregas/entrega-08-rate-limiting.md) |
| 09 | Verificação de e-mail e recuperação de senha | Concluída localmente | [Entrega 09](entregas/entrega-09-email.md) |
| 10 | Gestão de conta, privacidade e LGPD | Concluída localmente | [Entrega 10](entregas/entrega-10-lgpd.md) |
| 11 | Segredos, perfis de ambiente e proteção da demo | Concluída localmente | [Entrega 11](entregas/entrega-11-perfis.md) |
| 12 a 20 | Operação, administração e produto | Planejadas | [Roadmap completo](entregas/README.md) |

As Entregas 01 a 11 foram implementadas e validadas no ambiente local. A primeira execução remota verde da CI e a proteção da branch `main` permanecem como passos manuais.

## Como a documentação está organizada

```text
docs/
├── assets/
│   ├── etapa-01/         # Landing page em desktop, tablet, mobile, menu e toast
│   ├── etapa-02/         # Área do aluno em desktop, mobile, menu, prática e 404
│   └── etapa-03/         # Login, painel, prática, perfil e persistência
├── api/
│   ├── README.md         # Uso da API, autenticação, erros e regeneração
│   └── openapi.json      # Contrato OpenAPI 3.1 gerado e versionado
├── entregas/
│   ├── README.md         # Análise de gaps e roadmap de 20 entregas
│   ├── entrega-01-testes-de-integracao.md
│   ├── entrega-02-git-ci.md
│   ├── entrega-03-lint.md
│   ├── entrega-04-testes.md
│   ├── entrega-05-acessibilidade.md
│   ├── entrega-06-openapi.md
│   ├── entrega-07-sessao.md
│   ├── entrega-08-rate-limiting.md
│   ├── entrega-09-email.md
│   ├── entrega-10-lgpd.md
│   └── entrega-11-perfis.md
├── etapas/
│   ├── etapa-01-pagina-inicial.md
│   ├── etapa-02-area-do-aluno.md
│   └── etapa-03-banco-de-dados.md
├── apresentacao/
│   ├── index.html        # Deck navegável de 18 slides
│   ├── digitacourse-apresentacao.pptx
│   ├── digitacourse-apresentacao.pdf
│   ├── roteiro-arguicao.md
│   └── README.md
├── hospedagem.md         # Receita de deploy temporário no Render
└── README.md
```

Cada etapa e cada entrega de evolução devem registrar, no mínimo:

- objetivo e contexto;
- escopo entregue e itens deliberadamente fora de escopo;
- decisões de produto, design e tecnologia;
- arquivos e estrutura criados;
- comportamento da interface e responsividade;
- acessibilidade, desempenho e SEO;
- validações realizadas;
- limitações, provisões e próximos passos;
- critérios de aceite, quando aplicável.

## Apresentação

O material de avaliação do projeto está em [`apresentacao/`](apresentacao/README.md): deck navegável de 18 slides, PPTX e PDF autônomos e roteiro de arguição. Para apresentar em outra máquina, use o PPTX ou o PDF; os dois arquivos são auto-contidos. Para editar, use `apresentacao/index.html` no computador de desenvolvimento.

## Hospedagem temporária

A receita para publicar front-end, API e PostgreSQL no plano free do Render está em [`hospedagem.md`](hospedagem.md). O `render.yaml` e o `backend/Dockerfile` já deixam o deploy pronto; é preciso ter o repositório no GitHub e uma conta no Render.

## Contexto do produto

O DigitaCourse é uma plataforma de treinamento de digitação, proposta como projeto acadêmico na Fatec Praia Grande (Baixada Santista/SP). O produto planejado inclui autenticação, trilhas, lições, exercícios interativos, métricas de WPM e precisão, histórico de progresso, gamificação e notificações.

A arquitetura do projeto é composta por front-end React, API Spring Boot e banco PostgreSQL. A Etapa 01 cobre a camada pública de apresentação; a Etapa 02 cobre a experiência do aluno no front-end; a Etapa 03 conecta essa experiência a uma API real, com autenticação JWT, senhas BCrypt e persistência de contas, catálogo, progresso, preferências e notificações no PostgreSQL.

O envio transacional de e-mail, a verificação de endereço, a recuperação de senha, a gestão de conta e a proteção de perfis foram implementados nas Entregas 06 a 11. A área administrativa e a operação de produção completa seguem planejadas no roadmap de evolução.

## Artefatos de referência

Os documentos de planejamento que orientaram esta entrega (termo de abertura, declaração de escopo, plano de requisitos, documento de arquitetura, EAP e cronograma) foram fornecidos separadamente no início do projeto. O cronograma também está disponível em [`Cronograma_DigitaCourse/`](../Cronograma_DigitaCourse/).
