# Entrega 06 — Contrato OpenAPI e documentação viva da API

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Fundação e qualidade |
| **Dependências** | Entrega 01 |
| **Documento da API** | [API — contrato e uso](../../api/README.md) |
| **Contrato estático** | [openapi.json](../../api/openapi.json) |

## 1. Objetivo

Tornar o contrato da API explícito, navegável e verificável, reduzindo o conhecimento implícito entre o front-end e o back-end.

Antes desta entrega, os endpoints existiam apenas nos controllers e nos testes. Não havia especificação publicada, esquema de autenticação documentado nem garantia automatizada de que as rotas continuariam no contrato.

## 2. Escopo entregue

- springdoc-openapi 2.8.9 no backend;
- metadados do contrato com título, versão `0.3.0`, descrição, contato e servidor atual;
- esquema de segurança `bearerAuth` do tipo HTTP Bearer/JWT;
- anotações `@Tag`, `@Operation` e `@ApiResponse` nos controllers e DTOs relevantes;
- personalização que adiciona `400` em todas as operações, `401` nas rotas autenticadas e em `login`/`refresh`, e `429` nas rotas com rate limiting, com exemplos;
- Swagger UI habilitado em `dev` e `test` e desabilitado em `prod`;
- especificação estática versionada em `docs/api/openapi.json`;
- teste de contrato que gera e valida a especificação;
- README da API com rotas, autenticação, erros, exemplos e processo de evolução.

## 3. Decisões técnicas

### springdoc em vez de contrato escrito à mão

A especificação é derivada dos controllers e das anotações. Isso reduz a chance de o documento divergir do código e permite que o teste de contrato falhe quando uma rota desaparece.

### Swagger fora de produção

Swagger UI é uma ferramenta de desenvolvimento. Em produção, `DIGITACOURSE_OPENAPI_ENABLED` é `false` por padrão e o `ProductionConfigValidator` recusa a inicialização se a documentação for habilitada. O contrato continua disponível como arquivo estático em `docs/api/openapi.json`.

### Contrato gerado por teste

O `OpenApiContractTest` sobe o contexto com MockMvc, gera `/v3/api-docs` e grava `target/openapi.json`. A cópia para `docs/api/` é um passo deliberado, revisado junto com o código.

### Erros comuns sem duplicação

O `OpenApiCustomizer` percorre todas as operações e adiciona os erros comuns apenas quando o controller ainda não os declarou. O `400` entra em todas as operações; o `401`, nas rotas autenticadas e em `login`/`refresh`; o `429`, nas rotas com rate limiting. Assim, respostas específicas continuam prevalecendo.

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/pom.xml` | Dependência `springdoc-openapi-starter-webmvc-ui` |
| `backend/.../config/OpenApiConfig.java` | Metadados, segurança e respostas comuns |
| `backend/.../web/AuthController.java` | Anotações dos fluxos de autenticação |
| `backend/.../web/MeController.java` | Anotações dos fluxos de conta e privacidade |
| `backend/.../web/ApiExceptionHandler.java` | Formato real dos erros |
| `backend/src/test/.../OpenApiContractTest.java` | Geração e validação do contrato |
| `docs/api/openapi.json` | Contrato estático publicado |
| `docs/api/README.md` | Guia de uso da API |

## 5. Como validar

```bash
cd backend
mvn -B -Dtest=OpenApiContractTest test
```

Com a API local em execução:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

O teste verifica:

- título, versão e servidor;
- presença do esquema `bearerAuth`;
- todas as rotas esperadas;
- respostas comuns com exemplos e aplicadas por tipo de rota;
- ausência de erros de geração.

## 6. Resultados

- Contrato gerado com **25 caminhos** e respostas comuns por tipo de rota.
- `OpenApiContractTest`: 1 teste, 0 falhas.
- Suíte completa do backend: **55 testes**, 0 falhas, `BUILD SUCCESS`.
- Swagger validado em `dev`; desabilitado em `prod` pelo perfil e pelo validador.
- O endpoint `/api/dev/mailbox` aparece no contrato por ser gerado no perfil `test`, mas não existe em produção.

## 7. Limitações e próximos passos

- Não há portal público para desenvolvedores, SDKs ou versionamento por URL.
- A paginação e os endpoints administrativos entram nas Entregas 15 a 18 e deverão atualizar o contrato.
- O JSON é copiado manualmente após a geração; a CI ainda não compara o arquivo versionado com o gerado. Isso pode ser automatizado em uma entrega de operação.

## 8. Critérios de aceite

- [x] Todos os endpoints atuais aparecem na especificação.
- [x] O esquema de autenticação Bearer está documentado.
- [x] Erros e validações têm exemplos.
- [x] A geração da especificação é validada por teste.
- [x] O README aponta para a documentação da API.
