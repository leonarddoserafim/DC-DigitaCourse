# Entrega 08 — Rate limiting e proteção contra abuso

| Campo | Valor |
| --- | --- |
| **Status** | Concluída localmente em 03/12/2026 |
| **Fase** | Segurança e identidade |
| **Dependências** | Entrega 07 |

## 1. Objetivo

Proteger login, cadastro, recuperação de senha, confirmação de e-mail, demo e refresh contra automação, força bruta e rajadas.

Antes desta entrega, qualquer cliente podia tentar senhas indefinidamente e criar contas em sequência. Não havia `429`, `Retry-After`, backoff nem leitura controlada de IP atrás de proxy.

## 2. Escopo entregue

- limite por IP para `login`, `signup`, `forgot-password`, `reset-password`, `verify-email`, reenvio de confirmação, `demo`, restauração da demo e `refresh`;
- limite por conta para login, independente do IP de origem;
- janela fixa configurável, com `429` e cabeçalho `Retry-After`;
- backoff progressivo após falhas de login: 30 s, 120 s e 600 s;
- sucesso de login limpa o histórico de falhas daquela combinação e-mail + IP;
- limite por conta zera ao final da janela;
- leitura de `Forwarded`, `X-Forwarded-For` e `X-Real-IP` somente quando `app.security.trust-forwarded-headers=true`;
- logs de bloqueio e contadores em memória de permitidas, bloqueadas e operações;
- limites diferentes por perfil, com valores altos em `test`;
- testes de limite por IP, por conta, backoff e requisições de leitura.

## 3. Decisões técnicas

### Janela fixa em memória

A implementação usa `ConcurrentHashMap` com janela fixa de 60 segundos. É simples, sem dependência externa e suficiente para uma instância. O contador é limpo oportunisticamente a cada 512 operações para não crescer indefinidamente.

A limitação é conhecida: com múltiplas instâncias, cada uma teria seus próprios contadores. Redis ou um gateway entram em uma entrega de escala.

### Limite por IP e por conta

O filtro HTTP aplica o limite por IP antes de chegar ao controller. O login ainda aplica um segundo limite por e-mail normalizado. Isso impede que um atacante contorne o limite trocando de IP, sem transformar o limite por IP em bloqueio global de toda a rede.

O limite por conta conta tentativas, não apenas falhas. Um usuário legítimo que errou a senha oito vezes em um minuto espera a janela terminar; o backoff por falhas continua valendo em paralelo.

### Backoff por falhas

O `LoginThrottleService` mantém falhas por e-mail + IP dentro de uma janela de 15 minutos. Ao atingir o limiar, bloqueia por 30 segundos. Se as falhas continuarem, o próximo bloqueio é de 120 segundos e depois 600 segundos. Login bem-sucedido remove o estado.

### IP atrás de proxy

`ClientIpResolver` só confia em cabeçalhos de proxy quando a opção é habilitada. O padrão é `false` em `dev` e `test`; em `prod`, o Render usa o perfil com `true`, porque a aplicação está atrás do proxy da plataforma.

## 4. Arquivos principais

| Arquivo | Papel |
| --- | --- |
| `backend/.../config/RateLimitProperties.java` | Limites e janelas configuráveis |
| `backend/.../security/RateLimitService.java` | Janela fixa, contadores e métricas |
| `backend/.../security/RateLimitFilter.java` | Limite HTTP por IP |
| `backend/.../security/LoginThrottleService.java` | Backoff e limite por conta |
| `backend/.../security/ClientIpResolver.java` | IP real com confiança explícita no proxy |
| `backend/.../web/RateLimitExceededException.java` | Resposta `429` |
| `backend/.../web/ApiExceptionHandler.java` | Corpo JSON e `Retry-After` |
| `backend/.../service/AuthService.java` | Aplicação do limite por conta no login |
| `backend/src/test/.../RateLimitIntegrationTest.java` | Limites por IP |
| `backend/src/test/.../AccountRateLimitIntegrationTest.java` | Limite por conta |
| `backend/src/test/.../LoginBackoffIntegrationTest.java` | Backoff e limpeza de falhas |

## 5. Como validar

```bash
cd backend
mvn -B -Dtest=RateLimitIntegrationTest,AccountRateLimitIntegrationTest,LoginBackoffIntegrationTest test
```

Cenários cobertos:

- cadastro acima do limite por IP retorna `429` com `Retry-After`;
- login acima do limite por IP retorna `429` antes de validar credenciais;
- login acima do limite por conta retorna `429` mesmo com senha correta;
- falhas repetidas bloqueiam a conta temporariamente;
- login bem-sucedido limpa o histórico de falhas;
- `GET` no catálogo não consome limite de autenticação.

## 6. Resultados

- `RateLimitIntegrationTest`: 3 testes.
- `AccountRateLimitIntegrationTest`: 1 teste.
- `LoginBackoffIntegrationTest`: 2 testes.
- Todos os 6 testes verdes na execução direcionada.
- Suíte completa permanece verde após a inclusão do limite por conta.

## 7. Limitações e próximos passos

- Contadores são locais à instância; escala horizontal exige armazenamento compartilhado.
- Não há captcha nem desafio progressivo; o gancho pode ser adicionado ao filtro.
- O limite por conta pode ser usado para bloquear temporariamente uma conta específica; o prazo curto da janela reduz o impacto.
- Não há painel de métricas; os contadores existem em memória para consulta interna e testes.

## 8. Critérios de aceite

- [x] Limites estão documentados e configuráveis.
- [x] Login e cadastro retornam `429` ao exceder a política.
- [x] Usuários legítimos não ficam bloqueados indefinidamente.
- [x] Bloqueios geram log e métrica.
- [x] Testes cobrem janela, reset e `Retry-After`.
