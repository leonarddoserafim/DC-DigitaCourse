# API do DigitaCourse

Contrato REST da API Spring Boot, documentado com springdoc-openapi e publicado como especificação estática em [`openapi.json`](openapi.json).

| Campo | Valor |
| --- | --- |
| **Versão do contrato** | 0.3.0 |
| **Formato** | OpenAPI 3.1 |
| **Autenticação** | Bearer JWT de curta duração + refresh token rotativo |
| **Base local** | `http://localhost:8080/api` |
| **Especificação estática** | [`docs/api/openapi.json`](openapi.json) |

---

## 1. Como abrir a documentação interativa

Com o perfil `dev` (padrão), a API sobe com Swagger UI habilitado:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

O Swagger só é exposto em `dev` e `test`. Em `prod`, `DIGITACOURSE_OPENAPI_ENABLED` é `false` por padrão e o `ProductionConfigValidator` falha se alguém tentar habilitá-lo.

Para experimentar endpoints autenticados no Swagger:

1. Execute `POST /api/auth/demo` ou `POST /api/auth/login`.
2. Copie o campo `token` da resposta.
3. Clique em **Authorize** e informe o token no esquema `bearerAuth`.
4. Use `POST /api/auth/refresh` quando o access token expirar (15 minutos por padrão).

---

## 2. Endpoints publicados

### Autenticação e identidade

| Método | Rota | Autenticação | Descrição |
| --- | --- | --- | --- |
| `POST` | `/api/auth/signup` | Pública | Cria conta e envia confirmação de e-mail |
| `POST` | `/api/auth/login` | Pública | Autentica e cria sessão |
| `POST` | `/api/auth/demo` | Pública | Entra na conta demo, quando habilitada |
| `POST` | `/api/auth/refresh` | Refresh token | Rotaciona o refresh e emite novo access token |
| `POST` | `/api/auth/logout` | Pública | Revoga a sessão no servidor |
| `POST` | `/api/auth/verify-email` | Token | Confirma o e-mail |
| `POST` | `/api/auth/forgot-password` | Pública | Solicita recuperação sem revelar se o e-mail existe |
| `POST` | `/api/auth/reset-password` | Token | Redefine a senha e revoga as sessões |
| `POST` | `/api/auth/confirm-email-change` | Token | Confirma a alteração de e-mail |

### Conta, segurança e privacidade

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/api/me` | Estado completo da conta |
| `PATCH` | `/api/me` | Nome, meta e preferências |
| `POST` | `/api/me/reset-progress` | Apaga tentativas e lições concluídas |
| `POST` | `/api/me/restore-demo` | Restaura a demo, quando habilitada |
| `GET` | `/api/me/sessions` | Lista sessões ativas |
| `DELETE` | `/api/me/sessions/{sessionId}` | Revoga uma sessão |
| `DELETE` | `/api/me/sessions` | Revoga todas as sessões |
| `POST` | `/api/me/password` | Troca a senha com confirmação da atual |
| `PATCH` | `/api/me/email` | Solicita alteração de e-mail |
| `DELETE` | `/api/me` | Exclui a conta com confirmação `EXCLUIR` |
| `GET` | `/api/me/export` | Exporta os dados pessoais em JSON |
| `GET` | `/api/me/consents` | Lista consentimentos versionados |
| `POST` | `/api/me/consents` | Registra os consentimentos atuais |
| `POST` | `/api/me/verify-email/resend` | Reenvia a confirmação de e-mail |

### Conteúdo e aprendizagem

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/api/catalog` | Trilhas, módulos e lições |
| `POST` | `/api/lessons/{lessonId}/attempts` | Registra uma tentativa e devolve o resultado |
| `PATCH` | `/api/notifications/{notificationId}/read` | Marca uma notificação como lida |
| `PATCH` | `/api/notifications/read-all` | Marca todas como lidas |
| `GET` | `/api/health` | Saúde da API e do banco |

### Apoio ao desenvolvimento

| Método | Rota | Disponibilidade |
| --- | --- | --- |
| `GET` | `/api/dev/mailbox` | Apenas `dev` e `test` |
| `GET` | `/v3/api-docs` | Apenas com OpenAPI habilitado |
| `GET` | `/swagger-ui.html` | Apenas com OpenAPI habilitado |

`GET /api/dev/mailbox?to=alguem@example.com` devolve o último e-mail capturado para o endereço. Sem `to`, devolve a caixa em memória (até 100 mensagens). O endpoint não existe no perfil `prod`.

---

## 3. Autenticação e sessão

1. `POST /api/auth/login` devolve `token` (access JWT), `refreshToken` (opaco), `expiresIn` e o estado da conta.
2. O access token carrega `sub`, `sid` e `ver`; a API valida a sessão e a versão a cada requisição. Logout e revogação invalidam o access token imediatamente, sem esperar a expiração.
3. Ao receber `401`, o front-end chama `POST /api/auth/refresh` uma única vez e repete a requisição original.
4. O refresh token é rotativo e de uso único. Reutilizar um refresh já consumido revoga a sessão inteira.
5. `POST /api/auth/logout` aceita `{ "refreshToken": "..." }` e revoga a sessão correspondente.

O armazenamento no navegador segue em `localStorage`, com access curto, refresh rotativo e revogação no servidor. A decisão e as compensações estão na [Entrega 07](../entregas/entrega-07-sessao.md).

---

## 4. Formato dos erros

Erros de negócio, validação e autenticação usam JSON simples:

```json
{
  "status": 400,
  "message": "Informe um e-mail válido."
}
```

Limites de requisição acrescentam `retryAfterSeconds` e o cabeçalho `Retry-After`:

```http
HTTP/1.1 429 Too Many Requests
Retry-After: 42

{
  "status": 429,
  "message": "Muitas solicitações. Aguarde antes de tentar novamente.",
  "retryAfterSeconds": 42
}
```

| Status | Uso |
| --- | --- |
| `400` | Corpo inválido, validação ou token expirado |
| `401` | Credenciais inválidas, sessão ausente, expirada ou revogada |
| `404` | Recurso ou rota inexistente; demo desabilitada |
| `409` | Conflito, como e-mail já cadastrado ou ação proibida na demo |
| `429` | Limite por IP, por conta ou backoff de login |
| `500` | Erro inesperado, sem detalhes internos na resposta |

O `OpenApiConfig` acrescenta as respostas comuns por tipo de rota: `400` em todas as operações, `401` nas rotas autenticadas e em `login`/`refresh`, e `429` nas rotas com rate limiting. O teste de contrato garante que continuem presentes.

---

## 5. Exemplos com `curl`

```bash
# Login na conta demo
curl -X POST http://localhost:8080/api/auth/demo

# Login comum
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"marina@digitacourse.com","password":"demo1234"}'

# Consultar a conta
curl http://localhost:8080/api/me \
  -H "Authorization: Bearer SEU_ACCESS_TOKEN"

# Renovar a sessão
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"SEU_REFRESH_TOKEN"}'

# Ler a caixa de e-mail local
curl "http://localhost:8080/api/dev/mailbox?to=voce@example.com"
```

---

## 6. Como regenerar a especificação

O contrato é gerado a partir das anotações e dos controllers durante os testes:

```bash
cd backend
mvn -B -Dtest=OpenApiContractTest test
cp target/openapi.json ../docs/api/openapi.json
```

O teste `OpenApiContractTest` valida que:

- a especificação é gerada com título, versão e servidor;
- o esquema `bearerAuth` existe;
- todos os endpoints esperados aparecem;
- as respostas comuns `400`, `401` e `429` têm conteúdo e exemplos.

Ao criar ou alterar um endpoint:

1. Atualize o controller e os DTOs.
2. Rode o teste de contrato.
3. Copie o JSON para `docs/api/openapi.json`.
4. Atualize a tabela deste README quando a rota for nova.
5. Registre a mudança na entrega correspondente.

O projeto ainda não versiona a API por URL (`/v1`); a versão do contrato é informativa e acompanha a etapa atual do produto.

---

## 7. Limitações conhecidas

- Não há portal público para desenvolvedores nem geração de SDK.
- A API não tem paginação; o histórico completo ainda volta em `/api/me` (Entrega 15).
- Rate limiting é em memória; múltiplas instâncias não compartilham contadores.
- Não há endpoint de introspecção de token nem documentação de webhooks.
