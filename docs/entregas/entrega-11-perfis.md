# Entrega 11 — Segredos, perfis de ambiente e proteção da demo

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Segurança e identidade |
| **Dependências** | Entrega 07 |
| **Exemplo de configuração** | [`.env.example`](../../.env.example) |

## 1. Objetivo

Impedir que configurações de desenvolvimento cheguem a ambientes publicados e reduzir o risco de a demo ser usada como porta de entrada em produção.

Antes desta entrega, o segredo JWT tinha um valor padrão conhecido, a demo era pública e recriada automaticamente, e não havia validação de configuração na inicialização.

## 2. Escopo entregue

- perfis `dev`, `test` e `prod` com configurações distintas;
- `@ConfigurationPropertiesScan` para propriedades tipadas;
- validador de produção com falha rápida na inicialização;
- segredo JWT obrigatório, com no mínimo 32 bytes e bloqueio de valores de desenvolvimento;
- banco de produção obrigatoriamente PostgreSQL, com usuário e senha;
- CORS de produção sem `localhost`, `127.0.0.1` ou `*`;
- demo desabilitada por padrão em produção;
- opt-in explícito `DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true` para avaliação temporária;
- restauração da demo exigindo conta autenticada;
- Swagger/OpenAPI desabilitado em produção;
- SMTP validado quando o modo é `smtp`, com alerta quando o modo é `log`;
- `DIGITACOURSE_APP_BASE_URL` obrigatoriamente `https://` em produção;
- `.env.example` sem valores reais;
- `render.yaml` com perfil `prod`, variáveis ligadas ao banco e opt-in documentado da demo;
- roteiro de rotação de segredos.

## 3. Decisões técnicas

### Falha rápida em produção

`ProductionConfigValidator` roda em `@PostConstruct`. Se qualquer requisito estiver ausente ou inseguro, a aplicação não sobe. Isso evita descobrir uma configuração fraca somente depois do deploy.

### Demo desligada por padrão

`DIGITACOURSE_DEMO_ENABLED=false` é o padrão em `prod`. A conta demo não é criada pelo inicializador e `/api/auth/demo` responde `404`. `POST /api/me/restore-demo` também fica indisponível.

Para a avaliação acadêmica no Render, o Blueprint habilita explicitamente:

```text
DIGITACOURSE_DEMO_ENABLED=true
DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true
```

O validador registra um alerta. Fora desse contexto, o opt-in deve ser removido e a demo desligada.

### Restauração autenticada

A restauração da demo deixou de ser pública. O endpoint exige access token e registra auditoria `DEMO_RESTORED`. Isso não impede um aluno autenticado de restaurar a demo, mas elimina o acionamento anônimo.

### Segredos fora do repositório

O `render.yaml` usa `generateValue: true` para o JWT e referências ao banco para host, porta, nome, usuário e senha. O `.env.example` contém apenas nomes e valores de exemplo. Nenhum segredo real é versionado.

### URL JDBC composta

O Render fornece host, porta e nome separados. O perfil `prod` monta a URL JDBC quando `DIGITACOURSE_DB_URL` não é informada, mantendo a possibilidade de sobrescrever com uma URL completa em outros ambientes.

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/src/main/resources/application.yml` | Configuração comum e variáveis |
| `backend/src/main/resources/application-dev.yml` | Padrões locais |
| `backend/src/main/resources/application-prod.yml` | Requisitos de produção |
| `backend/.../config/ProductionConfigValidator.java` | Validação com falha rápida |
| `backend/.../config/DemoProperties.java` | Flag da demo |
| `backend/.../config/DemoDataInitializer.java` | Seed condicionado à demo |
| `backend/.../service/AuthService.java` | Bloqueio de demo e restauração autenticada |
| `backend/src/test/resources/application-test.yml` | Perfil de testes |
| `.env.example` | Catálogo de variáveis |
| `render.yaml` | Blueprint do Render com perfil `prod` |

## 5. Variáveis de produção

| Variável | Obrigatória | Observação |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE=prod` | Sim | Ativa o validador |
| `DIGITACOURSE_DB_URL` ou host/porta/nome | Sim | PostgreSQL |
| `DIGITACOURSE_DB_USER` | Sim | — |
| `DIGITACOURSE_DB_PASSWORD` | Sim | — |
| `DIGITACOURSE_JWT_SECRET` | Sim | 32+ bytes, sem valor de desenvolvimento |
| `DIGITACOURSE_CORS_ALLOWED_ORIGINS` | Sim | Sem localhost ou curinga |
| `DIGITACOURSE_APP_BASE_URL` | Sim | `https://` |
| `DIGITACOURSE_MAIL_MODE` | Sim | `smtp` ou `log` |
| `DIGITACOURSE_MAIL_HOST` / `FROM` | Com `smtp` | — |
| `DIGITACOURSE_DEMO_ENABLED` | Não | `false` por padrão |
| `DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION` | Não | Só para avaliação temporária |
| `DIGITACOURSE_OPENAPI_ENABLED` | Não | Deve ser `false` |

## 6. Rotação de segredos

1. Gere um novo segredo com pelo menos 32 bytes aleatórios.
2. Atualize `DIGITACOURSE_JWT_SECRET` no ambiente.
3. Faça o deploy.
4. Todos os access e refresh tokens antigos deixam de ser aceitos; os usuários entram novamente.
5. Para o banco, altere a senha no provedor, atualize a variável e faça o deploy.
6. Para SMTP, rotacione a credencial no provedor e atualize as variáveis.
7. Registre a data da rotação no histórico operacional.

## 7. Como validar

```bash
cd backend
mvn -B -Dtest=DemoDisabledIntegrationTest,ProductionConfigValidatorTest test
```

Cenários cobertos:

- demo desabilitada responde `404` e não cria sessão;
- restauração da demo também responde `404`;
- Swagger e OpenAPI ficam indisponíveis;
- configuração completa de produção é aceita;
- segredo curto ou de desenvolvimento falha;
- banco não PostgreSQL, CORS com localhost e URL sem HTTPS falham;
- demo em produção sem opt-in falha;
- OpenAPI habilitado em produção falha;
- SMTP sem host ou remetente falha.

## 8. Resultados

- `DemoDisabledIntegrationTest`: 3 testes, 0 falhas.
- `ProductionConfigValidatorTest`: 5 testes, 0 falhas.
- `render.yaml` atualizado para `prod`, com demo explicitamente habilitada apenas para a avaliação.
- `.env.example` criado sem segredos reais.
- Suíte completa do backend verde após as mudanças.

## 9. Limitações e próximos passos

- Não há cofre gerenciado de segredos; o Render injeta variáveis no processo.
- O opt-in da demo é uma decisão consciente para a banca, não um padrão de produção.
- A rotação do segredo JWT encerra todas as sessões, sem período de transição com duas chaves.
- A validação cobre o essencial; controles de infraestrutura entram na Entrega 13.

## 10. Critérios de aceite

- [x] Produção não inicia com segredo padrão ou fraco.
- [x] A conta demo não é recriada automaticamente em produção.
- [x] A restauração da demo não é pública em produção.
- [x] Cada perfil tem configuração documentada.
- [x] Nenhum segredo real está no repositório.
- [x] Testes cobrem as validações de configuração.
