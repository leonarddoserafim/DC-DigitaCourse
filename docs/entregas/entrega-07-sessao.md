# Entrega 07 — Endurecimento de sessão e autenticação

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Segurança e identidade |
| **Dependências** | Entregas 01 e 06 |
| **Contrato relacionado** | [API — autenticação](../../api/README.md) |

## 1. Objetivo

Reduzir o impacto de um token vazado e permitir encerrar sessões de verdade.

Antes desta entrega, o login emitia um único JWT válido por sete dias, sem refresh, revogação, lista de dispositivos ou detecção de reuso. Um logout apenas apagava o token do navegador; o token continuava aceito pela API até expirar.

## 2. Escopo entregue

- access token JWT de **15 minutos**, com `sid` (sessão) e `ver` (versão de sessão);
- refresh token opaco, aleatório e armazenado apenas como hash SHA-256;
- refresh rotativo: cada uso consome o token anterior e emite outro;
- detecção de reuso: um refresh já consumido revoga a sessão inteira;
- persistência de `auth_sessions` e `refresh_tokens` na migração `V3__security_privacy.sql`;
- logout no servidor por refresh token;
- revogação de uma sessão específica e de todas as sessões;
- invalidação imediata do access token após logout, troca de senha, troca de e-mail ou revogação;
- lista de sessões ativas com dispositivo, IP, criação, último uso, expiração e indicação da sessão atual;
- renovação automática no front-end ao receber `401`, com uma única repetição da requisição;
- armazenamento de access e refresh no `localStorage`, com compensações documentadas;
- testes de rotação, reuso, logout, revogação e isolamento entre contas.

## 3. Decisões técnicas

### Access curto + refresh rotativo

O access token carrega `sub`, `email`, `name`, `sid`, `ver`, `type`, `iat` e `exp`. A cada requisição autenticada, o filtro valida a assinatura e confirma no banco se a sessão continua ativa e se `ver` corresponde à versão atual da conta.

Isso permite revogar imediatamente sem manter uma lista de access tokens. O custo é uma consulta por requisição autenticada, aceitável nesta escala e já preparada para otimização futura.

### Refresh opaco em vez de JWT

O refresh é um valor aleatório de alta entropia. O banco guarda somente o hash SHA-256, então um vazamento do banco não entrega refresh tokens utilizáveis. A rotação e o campo `replaced_by` permitem reconstruir a cadeia e detectar reuso.

### `noRollbackFor` na rotação

A revogação por reuso precisa sobreviver ao `401`. O método `AuthSessionService.rotate` usa `@Transactional(noRollbackFor = ApiException.class)` e `AuthService.refresh` não abre transação externa. Sem isso, a exceção de autenticação desfazia a revogação e o token reutilizado continuava aceito — falha encontrada e corrigida durante os testes.

### `localStorage` mantido, com compensações

A alternativa cookie `HttpOnly` + CSRF exigiria mudanças de CORS, proxy e testes E2E incompatíveis com o prazo desta rodada. A decisão foi manter o armazenamento atual e reduzir a janela de risco:

- access token curto;
- refresh rotativo e de uso único;
- revogação no servidor a cada requisição;
- logout que invalida a sessão;
- detecção de reuso;
- ausência de dados sensíveis no token além de nome e e-mail.

A dívida residual é XSS: se um script malicioso executar na origem, ainda pode ler os tokens. A mitigação definitiva continua recomendada para uma entrega futura.

### Renovação no cliente

O cliente HTTP guarda a promessa de refresh em andamento para evitar rajadas de renovação. Ao receber `401` em uma requisição autenticada:

1. chama `POST /api/auth/refresh` uma vez;
2. se renovar, repete a requisição original com `retry: false`;
3. se falhar, limpa access e refresh e devolve o `401`.

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/.../domain/AuthSession.java` | Sessão persistida |
| `backend/.../domain/RefreshToken.java` | Refresh com hash, consumo e substituição |
| `backend/.../security/AuthSessionService.java` | Criação, rotação, reuso, logout e revogação |
| `backend/.../security/AuthTokenService.java` | Tokens de e-mail de uso único |
| `backend/.../security/JwtService.java` | Emissão e validação do access token |
| `backend/.../security/JwtAuthenticationFilter.java` | Validação da sessão por requisição |
| `backend/.../web/AuthController.java` | Login, refresh, logout e demo |
| `backend/.../web/MeController.java` | Lista e revogação de sessões |
| `backend/src/main/resources/db/migration/V3__security_privacy.sql` | Tabelas e índices |
| `frontend/src/lib/api.js` | Refresh automático e armazenamento da sessão |
| `frontend/src/context/AppContext.jsx` | Login, logout e revogação |
| `frontend/src/pages/app/ProfilePage.jsx` | Sessões ativas e encerramento |

## 5. Como validar

```bash
cd backend
mvn -B -Dtest=SessionIntegrationTest test
```

Cenários cobertos:

- login cria access e refresh;
- refresh rotaciona e devolve um token diferente;
- refresh reutilizado retorna `401` e revoga a sessão;
- logout invalida o access token imediatamente;
- uma sessão não pode ser revogada por outro usuário;
- lista de sessões marca a atual e omite revogadas.

No front-end:

```bash
cd frontend
npm test -- api.test.js
```

Os testes verificam armazenamento da sessão completa, renovação em `401`, repetição da requisição, limpeza quando o refresh também expirou e envio do refresh no logout.

## 6. Resultados

- `SessionIntegrationTest`: 6 testes, 0 falhas.
- `api.test.js`: 15 testes, incluindo 5 novos de refresh, armazenamento e logout.
- Suíte do backend: **55 testes** verdes.
- Suíte do front-end: **50 testes** verdes; lint e build aprovados.
- Reuso de refresh agora revoga de fato a sessão, mesmo com a resposta `401`.

## 7. Limitações e próximos passos

- `localStorage` continua vulnerável a XSS; cookie `HttpOnly` + CSRF é a evolução recomendada.
- A validação da sessão faz uma consulta por requisição autenticada; pode ser otimizada com cache curto.
- Não há MFA, login social, biometria nem gestão de dispositivos com nomes amigáveis.
- Sessões expiradas permanecem no banco até uma limpeza futura.

## 8. Critérios de aceite

- [x] Access token tem vida curta e refresh token rotativo.
- [x] Logout invalida a sessão no servidor.
- [x] Token revogado não autentica.
- [x] Reuso de refresh token é detectado.
- [x] A decisão de armazenamento está documentada.
- [x] Testes cobrem os cenários de falha.
