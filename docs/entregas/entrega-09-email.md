# Entrega 09 — Verificação de e-mail e recuperação de senha

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Segurança e identidade |
| **Dependências** | Entregas 07 e 08 |

## 1. Objetivo

Confirmar a posse do e-mail e permitir recuperação de senha sem intervenção manual, com tokens de uso único e respostas que não revelam se um endereço existe.

Antes desta entrega, o cadastro não verificava o e-mail, a tela de recuperação apenas simulava o envio e não havia como redefinir a senha.

## 2. Escopo entregue

- abstração de e-mail com modos `log` e `smtp`;
- capturador local em memória, limitado a 100 mensagens, para `dev` e `test`;
- endpoint `GET /api/dev/mailbox` para inspecionar os e-mails capturados;
- tokens aleatórios de uso único, guardados apenas como hash SHA-256;
- confirmação de e-mail no cadastro, com validade de 24 horas;
- reenvio de confirmação autenticado;
- recuperação de senha com validade de 1 hora;
- redefinição de senha com revogação de todas as sessões;
- alteração de e-mail com confirmação no novo endereço, validade de 24 horas e revogação de sessões;
- respostas genéricas em `forgot-password` para evitar enumeração;
- templates em pt-BR com link para o front-end;
- telas de verificação, confirmação de alteração e redefinição de senha;
- testes de cadastro, reenvio, recuperação, redefinição e troca de e-mail.

## 3. Decisões técnicas

### Modo `log` como padrão local

`EmailService` usa `app.mail.mode`. Em `log`, a mensagem vai para `InMemoryMailbox` e para o log, sem SMTP. Em `smtp`, usa `JavaMailSender` com host, porta, autenticação e STARTTLS configuráveis.

O endpoint de caixa local só é registrado nos perfis `dev` e `test`. Em `prod`, o endpoint não existe; com `DIGITACOURSE_MAIL_MODE=log`, o validador emite alerta e nenhum e-mail real é enviado.

### Tokens opacos com hash

Os tokens são gerados com `SecureRandom` e codificados em Base64 URL-safe. O banco guarda apenas `sha256(token)`. Um vazamento do banco não permite usar os links.

Cada novo token do mesmo tipo invalida os anteriores ainda abertos. O consumo marca `used_at` e verifica expiração; um segundo uso retorna `400`.

### Respostas genéricas

`POST /api/auth/forgot-password` sempre retorna `202` com a mesma mensagem, exista ou não a conta. Quando a conta existe, o e-mail é enviado em silêncio; falhas de envio não mudam a resposta pública.

### Reenvio autenticado

O reenvio de confirmação exige access token e usa o e-mail da própria conta. Isso evita que um endpoint público seja usado para disparar mensagens a terceiros.

### Alteração de e-mail em duas etapas

O novo endereço fica em `pending_email`. O e-mail atual continua válido até a confirmação no novo endereço. Ao confirmar, a conta passa a usar o novo e-mail, marca `email_verified=true` e revoga todas as sessões.

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/.../service/EmailService.java` | Modos `log` e `smtp`, templates e links |
| `backend/.../service/InMemoryMailbox.java` | Caixa local com limite de 100 mensagens |
| `backend/.../web/DevMailboxController.java` | Consulta à caixa local em `dev`/`test` |
| `backend/.../security/AuthTokenService.java` | Emissão, invalidação e consumo de tokens |
| `backend/.../security/TokenHasher.java` | Hash SHA-256 e geração aleatória |
| `backend/.../domain/AuthToken.java` | Token, tipo, alvo, expiração e uso |
| `backend/.../service/AuthService.java` | Cadastro, verificação, recuperação e redefinição |
| `backend/.../service/AccountSecurityService.java` | Alteração de e-mail |
| `backend/src/main/resources/db/migration/V3__security_privacy.sql` | Tabela `auth_tokens` |
| `frontend/src/pages/auth/ForgotPasswordPage.jsx` | Solicitação real de recuperação |
| `frontend/src/pages/auth/ResetPasswordPage.jsx` | Nova senha por token |
| `frontend/src/pages/auth/TokenConfirmationPage.jsx` | Confirmação de e-mail e de alteração |
| `frontend/src/lib/api.js` | Endpoints de e-mail e senha |

## 5. Como validar

```bash
cd backend
mvn -B -Dtest=EmailFlowIntegrationTest test
```

Com a API local:

1. Crie uma conta em `POST /api/auth/signup`.
2. Abra `GET /api/dev/mailbox?to=seu@email.com`.
3. Copie o token do link e chame `POST /api/auth/verify-email`.
4. Solicite `POST /api/auth/forgot-password` e use o token em `POST /api/auth/reset-password`.
5. Verifique que o token não pode ser reutilizado e que as sessões antigas foram revogadas.

## 6. Resultados

- `EmailFlowIntegrationTest`: 5 testes, 0 falhas.
- Cadastro gera confirmação e marca `emailVerified` após o uso.
- Reenvio gera um token diferente do anterior.
- Recuperação devolve a mesma resposta para e-mail existente e inexistente.
- Redefinição consome o token, invalida sessões e troca a senha.
- Alteração de e-mail só passa a valer após a confirmação no novo endereço.
- Suíte do front-end: 50 testes verdes; lint e build aprovados.

## 7. Limitações e próximos passos

- Não há fila, retentativa ou histórico de entregas; o envio SMTP é síncrono.
- Bounce, descadastro e campanhas ficam para a Entrega 20.
- O modo `log` em produção é aceito com alerta para não bloquear a demo; um ambiente real deve usar SMTP.
- Não há template HTML; as mensagens são texto simples.

## 8. Critérios de aceite

- [x] Cadastro envia confirmação de e-mail.
- [x] Recuperação de senha funciona ponta a ponta.
- [x] Tokens expiram e não podem ser reutilizados.
- [x] A API não revela se um e-mail existe.
- [x] O ambiente de desenvolvimento captura e-mails localmente.
- [x] Testes cobrem os fluxos e falhas.
