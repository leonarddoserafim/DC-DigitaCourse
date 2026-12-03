# DigitaCourse API

API Spring Boot do DigitaCourse. Persiste contas, catálogo, tentativas, progresso, preferências, notificações, sessões e consentimentos no PostgreSQL, com autenticação JWT de curta duração, refresh token rotativo, senhas BCrypt e verificação de e-mail.

O projeto está na Etapa 03 e tem as Entregas 01 a 11 do [roadmap de evolução](../docs/entregas/README.md) concluídas localmente. O contrato REST está documentado em [`docs/api/`](../docs/api/README.md) e publicado como [OpenAPI 3.1](../docs/api/openapi.json).

## Stack

| Item | Versão |
| --- | --- |
| Java | 21 |
| Spring Boot | 3.4.5 |
| PostgreSQL | 17.6 |
| Flyway | Migrações V1, V2 e V3 |
| springdoc-openapi | 2.8.9 |
| JJWT | 0.12.6 |
| Maven | 3.9+ |
| Testes | JUnit 5, Spring Boot Test, MockMvc e AssertJ |
| CI | GitHub Actions com JDK 21 e PostgreSQL 17 |

## Perfis de ambiente

| Perfil | Uso | Banco | Demo | OpenAPI | E-mail |
| --- | --- | --- | --- | --- | --- |
| `dev` (padrão) | Desenvolvimento local | `digitacourse` | Habilitada | Habilitado | `log` |
| `test` | Suíte automatizada | `digitacourse_test` | Habilitada | Habilitado | `log` |
| `prod` | Ambiente publicado | Externo, via variáveis | Desabilitada por padrão | Desabilitado | `smtp` |

Em `prod`, o `ProductionConfigValidator` falha rápido na inicialização se faltar segredo forte, banco PostgreSQL, CORS público, URL `https://` ou, no modo `smtp`, host e remetente. A demo em produção exige `DIGITACOURSE_DEMO_ENABLED=true` e o opt-in explícito `DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true`.

## Banco de dados

Para o ambiente local:

```bash
initdb -D pgdata -U postgres --auth=trust --encoding=UTF8
pg_ctl -D pgdata -l pgdata.log -o "-p 5432" start
createdb -h 127.0.0.1 -p 5432 -U postgres digitacourse
```

O schema, o catálogo e as tabelas de segurança são aplicados automaticamente pelo Flyway na inicialização.

## Executar

```bash
mvn spring-boot:run
```

Ou:

```bash
mvn -B -DskipTests package
java -jar target/digitacourse-api-0.3.0.jar
```

A API sobe em `http://127.0.0.1:8080/api`.

```bash
curl http://127.0.0.1:8080/api/health
```

Com o perfil `dev`, a documentação interativa fica em:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

## Autenticação e sessão

- `POST /api/auth/login` devolve `token` (access JWT de 15 minutos), `refreshToken` (opaco), `expiresIn` e o snapshot da conta.
- O access token carrega `sub`, `sid` e `ver`; a API confere a sessão e a versão a cada requisição autenticada.
- O refresh token é rotativo e de uso único. Reutilizar um token já consumido revoga a sessão inteira.
- `POST /api/auth/logout` revoga a sessão no servidor; logout, troca de senha, troca de e-mail e revogação invalidam o access token imediatamente.
- `GET /api/me/sessions` lista as sessões ativas e `DELETE /api/me/sessions/{id}` encerra uma sessão.

O front-end guarda access e refresh no `localStorage` e renova a sessão automaticamente ao receber `401`, com uma única repetição da requisição. A decisão e a dívida residual de XSS estão na [Entrega 07](../docs/entregas/entrega-07-sessao.md).

## Endpoints

### Autenticação e identidade

| Método | Rota | Acesso |
| --- | --- | --- |
| `POST` | `/api/auth/signup` | Pública |
| `POST` | `/api/auth/login` | Pública |
| `POST` | `/api/auth/demo` | Pública, quando a demo está habilitada |
| `POST` | `/api/auth/refresh` | Refresh token |
| `POST` | `/api/auth/logout` | Pública |
| `POST` | `/api/auth/verify-email` | Token de e-mail |
| `POST` | `/api/auth/forgot-password` | Pública |
| `POST` | `/api/auth/reset-password` | Token de e-mail |
| `POST` | `/api/auth/confirm-email-change` | Token de e-mail |

### Conta, segurança e privacidade

| Método | Rota | Acesso |
| --- | --- | --- |
| `GET` | `/api/me` | JWT |
| `PATCH` | `/api/me` | JWT |
| `POST` | `/api/me/reset-progress` | JWT |
| `POST` | `/api/me/restore-demo` | JWT, quando a demo está habilitada |
| `GET` | `/api/me/sessions` | JWT |
| `DELETE` | `/api/me/sessions/{sessionId}` | JWT |
| `DELETE` | `/api/me/sessions` | JWT |
| `POST` | `/api/me/password` | JWT |
| `PATCH` | `/api/me/email` | JWT |
| `DELETE` | `/api/me` | JWT |
| `GET` | `/api/me/export` | JWT |
| `GET` | `/api/me/consents` | JWT |
| `POST` | `/api/me/consents` | JWT |
| `POST` | `/api/me/verify-email/resend` | JWT |

### Conteúdo, aprendizagem e apoio

| Método | Rota | Acesso |
| --- | --- | --- |
| `GET` | `/api/catalog` | Pública |
| `POST` | `/api/lessons/{lessonId}/attempts` | JWT |
| `PATCH` | `/api/notifications/{notificationId}/read` | JWT |
| `PATCH` | `/api/notifications/read-all` | JWT |
| `GET` | `/api/health` | Pública |
| `GET` | `/api/dev/mailbox` | Apenas `dev` e `test` |

As rotas protegidas esperam `Authorization: Bearer <token>`. O contrato completo, os erros e os exemplos estão em [`docs/api/README.md`](../docs/api/README.md).

## E-mail e recuperação de senha

`app.mail.mode` controla o envio:

| Modo | Comportamento |
| --- | --- |
| `log` | Renderiza a mensagem, grava no log e guarda em memória; `/api/dev/mailbox?to=...` mostra o último e-mail do endereço |
| `smtp` | Envia pelo Spring Mail com host, porta, autenticação e STARTTLS configuráveis |

Os tokens de confirmação e redefinição são aleatórios, de uso único e guardados apenas como hash SHA-256. A confirmação de cadastro vale 24 horas; a recuperação de senha, 1 hora. `POST /api/auth/forgot-password` responde de forma genérica para não revelar se o e-mail existe.

## Rate limiting

O `RateLimitFilter` aplica limites por IP em login, cadastro, recuperação, redefinição, verificação, demo, restauração e refresh. O login também tem limite por conta, independente do IP, e backoff progressivo após falhas (30 s, 120 s e 600 s). Ao exceder, a API responde `429` com `Retry-After`.

Os limites são configuráveis por variáveis (`DIGITACOURSE_RATE_LIMIT_*`) e ficam em memória, por instância. Em `test`, os valores são altos para não interferir na suíte; no E2E, o rate limiting é desligado.

## Testes de integração

A suíte usa Spring Boot Test, MockMvc e um PostgreSQL real no banco dedicado `digitacourse_test`. São **55 testes em 13 classes**:

| Classe | Testes | Cobertura |
| --- | --- | --- |
| `AccountIntegrationTest` | 8 | Perfil, preferências, tentativas, reset e restauração |
| `AuthIntegrationTest` | 9 | Cadastro, login, demo e validações |
| `SessionIntegrationTest` | 6 | Rotação, reuso, logout e revogação |
| `EmailFlowIntegrationTest` | 5 | Verificação, recuperação, redefinição e troca de e-mail |
| `PrivacyIntegrationTest` | 5 | Consentimentos, exportação, senha e exclusão |
| `ProductionConfigValidatorTest` | 5 | Configuração de produção válida e inválida |
| `NotificationIntegrationTest` | 4 | Leitura individual e em lote |
| `RateLimitIntegrationTest` | 3 | Limites por IP e `Retry-After` |
| `HealthAndCatalogIntegrationTest` | 3 | Saúde e catálogo |
| `DemoDisabledIntegrationTest` | 3 | Demo e OpenAPI desabilitados em produção |
| `LoginBackoffIntegrationTest` | 2 | Backoff e limpeza de falhas |
| `AccountRateLimitIntegrationTest` | 1 | Limite por conta |
| `OpenApiContractTest` | 1 | Geração e validação do contrato |

Na primeira execução, crie o banco:

```bash
createdb -h 127.0.0.1 -p 5432 -U postgres digitacourse_test
```

Depois execute:

```bash
mvn -B test
```

Resultado esperado: **55 testes, zero falhas**.

O perfil `test` aplica as migrações Flyway, restaura a demo antes de cada teste e remove os usuários criados pela suíte. Antes de qualquer limpeza, o teste confere se o banco atual é `digitacourse_test`; assim, o banco de desenvolvimento `digitacourse` não é alterado.

As variáveis opcionais são:

| Variável | Padrão |
| --- | --- |
| `DIGITACOURSE_TEST_DB_URL` | `jdbc:postgresql://127.0.0.1:5432/digitacourse_test` |
| `DIGITACOURSE_TEST_DB_USER` | `postgres` |
| `DIGITACOURSE_TEST_DB_PASSWORD` | vazio |
| `DIGITACOURSE_TEST_JWT_SECRET` | Chave exclusiva de teste com 32+ caracteres |

Detalhes da fundação: [Entrega 01](../docs/entregas/entrega-01-testes-de-integracao.md). O contrato é gerado pelo teste e pode ser copiado para a documentação:

```bash
mvn -B -Dtest=OpenApiContractTest test
cp target/openapi.json ../docs/api/openapi.json
```

## Integração contínua

O workflow [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) roda em push para `main`, pull requests para `main` e execução manual. O job de backend:

- sobe PostgreSQL 17 como serviço com health check;
- configura JDK 21 Temurin e cache Maven;
- executa `mvn -B test` em `backend/`;
- publica os relatórios Surefire como artefato.

O job de front-end executa `npm ci`, `npm run test`, `npm run lint`, `npm run format:check` e `npm run build` com Node.js 22. O job de E2E sobe PostgreSQL 17, configura JDK 21 e Node.js 22, instala Chromium e executa `npm run test:e2e:flows` contra a API real. O job de acessibilidade usa o mesmo ambiente e executa `npm run test:a11y`, bloqueando violações críticas ou sérias. Os quatro checks devem ficar verdes antes do merge.

O repositório já está publicado no GitHub. A primeira execução remota do workflow atual e a proteção da `main` ainda precisam ser concluídas; o procedimento está em [`CONTRIBUTING.md`](../CONTRIBUTING.md) e na [Entrega 02](../docs/entregas/entrega-02-git-ci.md).

## Variáveis de ambiente

O catálogo completo, sem valores reais, está em [`.env.example`](../.env.example). As principais:

| Variável | Padrão local | Observação |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` | Use `prod` em ambiente publicado |
| `DIGITACOURSE_DB_URL` | `jdbc:postgresql://127.0.0.1:5432/digitacourse` | Em `prod`, pode ser montada por host/porta/nome |
| `DIGITACOURSE_DB_HOST` / `PORT` / `NAME` | — | Alternativa à URL completa em `prod` |
| `DIGITACOURSE_DB_USER` / `PASSWORD` | `postgres` / vazio | Obrigatórias em `prod` |
| `DIGITACOURSE_JWT_SECRET` | Chave local de desenvolvimento | Em `prod`, 32+ bytes e sem valor de desenvolvimento |
| `DIGITACOURSE_JWT_ACCESS_MINUTES` | `15` | Vida do access token |
| `DIGITACOURSE_JWT_REFRESH_DAYS` | `30` | Vida do refresh token |
| `DIGITACOURSE_CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Em `prod`, sem localhost ou `*` |
| `DIGITACOURSE_TRUST_FORWARDED_HEADERS` | `false` | `true` apenas atrás de proxy conhecido |
| `DIGITACOURSE_MAIL_MODE` | `log` | `log` ou `smtp` |
| `DIGITACOURSE_MAIL_FROM` | `nao-responda@digitacourse.local` | Remetente |
| `DIGITACOURSE_APP_BASE_URL` | `http://localhost:5173` | Base dos links de e-mail; `https://` em `prod` |
| `DIGITACOURSE_DEMO_ENABLED` | `true` em `dev`, `false` em `prod` | Liga a conta e as rotas de demo |
| `DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION` | `false` | Opt-in consciente para avaliação temporária |
| `DIGITACOURSE_OPENAPI_ENABLED` | `true` em `dev`, `false` em `prod` | Swagger e `/v3/api-docs` |
| `DIGITACOURSE_RATE_LIMIT_ENABLED` | `true` | Limites por IP e por conta |
| `PORT` | `8080` | Porta HTTP |

## Conta demo

```text
E-mail: marina@digitacourse.com
Senha:  demo1234
```

A demo é criada no startup de forma idempotente. A restauração para 21 tentativas, 6 lições concluídas e 4 notificações exige uma sessão autenticada:

```bash
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/auth/demo | jq -r .token)
curl -X POST http://127.0.0.1:8080/api/me/restore-demo \
  -H "Authorization: Bearer $TOKEN"
```

Em produção, a demo fica desabilitada por padrão. O `render.yaml` usa opt-in explícito apenas para a avaliação acadêmica.

## Migrações

```text
src/main/resources/db/migration/
├── V1__schema.sql
├── V2__seed_catalog.sql
└── V3__security_privacy.sql
```

A `V3` adiciona `email_verified`, `pending_email` e `session_version` em `users`, além de `auth_sessions`, `refresh_tokens`, `auth_tokens`, `user_consents` e `audit_log`.

Nunca edite uma migração já aplicada. Crie `V4__descricao.sql`, `V5__descricao.sql` etc.

## Estrutura

```text
src/
├── main/
│   ├── java/com/digitacourse/api/
│   │   ├── config/       # Perfis, segurança, OpenAPI, rate limit e demo
│   │   ├── domain/       # Entidades JPA
│   │   ├── repository/   # Spring Data
│   │   ├── security/     # JWT, sessões, refresh, tokens, IP e throttling
│   │   ├── service/      # Regras de negócio, e-mail, LGPD e demo
│   │   └── web/          # Controllers, DTOs e erros
│   └── resources/
│       ├── application.yml
│       ├── application-dev.yml
│       ├── application-prod.yml
│       └── db/migration/ # Flyway V1 a V3
└── test/
    ├── java/com/digitacourse/api/        # 13 classes, 55 testes
    │   └── support/                      # Base, limpeza e guarda de banco
    └── resources/application-test.yml    # Banco digitacourse_test
```

## Limitações conhecidas

- O access e o refresh continuam no `localStorage`; cookie `HttpOnly` + CSRF é a evolução recomendada para eliminar a dívida de XSS.
- O rate limiting é em memória e não é compartilhado entre instâncias; escala horizontal exige Redis ou gateway.
- O envio SMTP é síncrono, sem fila, retentativa ou histórico de entregas.
- A validação da sessão faz uma consulta por requisição autenticada; pode ser otimizada com cache curto.
- Não há MFA, login social, administração, paginação do histórico nem observabilidade completa.
- A auditoria existe no banco, mas ainda não tem tela administrativa.
- O e-mail em modo `log` é aceito em produção com alerta para não bloquear a demo; um ambiente real deve usar SMTP.
- A CI está configurada, mas a primeira execução remota verde e a proteção da `main` são passos manuais.
- O roadmap completo está em [`docs/entregas/README.md`](../docs/entregas/README.md).
