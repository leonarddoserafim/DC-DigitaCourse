# Entrega 10 — Gestão de conta, privacidade e LGPD

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Segurança e identidade |
| **Dependências** | Entregas 07 e 09 |
| **Página pública** | `/privacidade` |

## 1. Objetivo

Dar autonomia ao aluno sobre seus dados e preparar o produto para exigências básicas de privacidade, sem depender de suporte manual.

Antes desta entrega, o aluno não conseguia trocar a senha ou o e-mail, encerrar sessões, exportar dados ou excluir a conta. Não havia consentimentos versionados, auditoria de ações sensíveis nem página de privacidade.

## 2. Escopo entregue

- troca de senha com confirmação da senha atual;
- exigência de nova senha diferente da atual;
- revogação de todas as sessões após troca de senha;
- alteração de e-mail em duas etapas, com confirmação no novo endereço;
- exclusão definitiva com senha e confirmação textual `EXCLUIR`;
- exclusão em cascata de preferências, tentativas, lições, notificações, sessões, refresh tokens, tokens de e-mail e consentimentos;
- exportação JSON com conta, preferências, progresso, tentativas, notificações, consentimentos, sessões e versões legais;
- registro de consentimentos `TERMS` e `PRIVACY` com versão `2026.1`;
- auditoria de ações sensíveis com IP e user agent;
- página pública de privacidade e LGPD em pt-BR;
- seção de segurança e privacidade no perfil do aluno;
- proteção da conta demo contra alteração de senha e exclusão;
- testes de consentimentos, exportação, troca de senha, exclusão e bloqueio da demo.

## 3. Decisões técnicas

### Exclusão definitiva, sem anonimização parcial

A conta é removida do banco. As tabelas com `user_id` usam `on delete cascade`, então os dados pessoais e de progresso desaparecem junto. `audit_log` não tem chave estrangeira e mantém o registro de segurança com o UUID, sem e-mail ou nome, para rastreabilidade de ações sensíveis.

Essa escolha é simples e compatível com o escopo acadêmico. Uma operação real pode exigir retenção legal de alguns registros ou anonimização em vez de exclusão.

### Confirmação forte

Excluir exige senha válida e a palavra `EXCLUIR`. A interface mostra um formulário dedicado, com aviso de que a ação não pode ser desfeita. A conta demo é bloqueada com `409` para não quebrar a apresentação.

### Exportação do próprio usuário

`GET /api/me/export` usa o usuário autenticado e nunca aceita um ID externo. O download é gerado no navegador a partir do JSON, com `Content-Disposition` na resposta. A ação gera `DATA_EXPORTED` na auditoria.

### Consentimentos versionados

O cadastro e o login demo registram automaticamente as versões atuais de termos e privacidade. O endpoint `POST /api/me/consents` permite registrar novamente as versões vigentes sem duplicar registros. Quando a versão muda, um novo consentimento é criado.

### Auditoria

As ações registradas incluem:

- `PASSWORD_CHANGED`
- `EMAIL_CHANGE_REQUESTED`
- `EMAIL_CHANGED`
- `ACCOUNT_DELETED`
- `DATA_EXPORTED`
- `SESSION_REVOKED`
- `SESSIONS_REVOKED`
- `DEMO_RESTORED`

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/.../service/AccountSecurityService.java` | Senha, e-mail e exclusão |
| `backend/.../service/ConsentService.java` | Consentimentos versionados |
| `backend/.../service/AuditService.java` | Registro de auditoria |
| `backend/.../web/MeController.java` | Endpoints de conta e privacidade |
| `backend/.../web/dto/AccountExportView.java` | Formato da exportação |
| `backend/.../web/dto/DeleteAccountRequest.java` | Senha e confirmação |
| `backend/src/main/resources/db/migration/V3__security_privacy.sql` | Consentimentos e auditoria |
| `frontend/src/pages/app/ProfilePage.jsx` | Segurança, sessões, exportação e exclusão |
| `frontend/src/pages/PrivacyPage.jsx` | Política de privacidade |
| `frontend/src/styles/global.css` | Estilos da página legal |
| `frontend/src/styles/app.css` | Estilos da seção de segurança |

## 5. Política de retenção adotada

| Dado | Retenção |
| --- | --- |
| Conta, preferências, progresso e tentativas | Enquanto a conta existir; apagados na exclusão |
| Sessões e refresh tokens | Até expirarem ou serem revogados; apagados com a conta |
| Tokens de e-mail | Até expirarem (1 h ou 24 h) ou serem usados; apagados com a conta |
| Consentimentos | Enquanto a conta existir |
| Auditoria | Mantida após a exclusão, sem nome ou e-mail, para segurança e obrigações legais |
| Logs de aplicação | Conforme a plataforma de hospedagem; não contêm senhas ou tokens |

## 6. Como validar

```bash
cd backend
mvn -B -Dtest=PrivacyIntegrationTest test
```

Cenários cobertos:

- cadastro registra dois consentimentos na versão `2026.1`;
- exportação contém conta, consentimentos, sessões e versões;
- exportação gera auditoria `DATA_EXPORTED`;
- troca de senha recusa senha atual errada, revoga sessões e audita;
- exclusão recusa confirmação diferente de `EXCLUIR`, apaga a conta e impede login;
- conta demo não permite trocar senha nem excluir.

No front-end, o perfil permite executar os fluxos e a página `/privacidade` documenta direitos, retenção e contato.

## 7. Resultados

- `PrivacyIntegrationTest`: 5 testes, 0 falhas.
- Exportação validada com `Content-Disposition` e dados do próprio usuário.
- Exclusão removeu o usuário e invalidou o login.
- Suíte do front-end: 50 testes verdes; lint e build aprovados.

## 8. Limitações e próximos passos

- A página de privacidade é técnica e acadêmica; não substitui parecer jurídico.
- Não há DPO externo, fluxo de requisição formal ou prazo de resposta automatizado.
- A auditoria não tem tela administrativa nem exportação; isso depende das Entregas 16 e 18.
- A retenção de logs da plataforma depende da configuração do Render.

## 9. Critérios de aceite

- [x] O aluno consegue trocar senha e e-mail com segurança.
- [x] A exclusão remove os dados previstos.
- [x] A exportação entrega os dados do próprio usuário.
- [x] Consentimentos e versões ficam registrados.
- [x] A política de retenção está documentada.
- [x] Testes cobrem autorização e cascatas.
