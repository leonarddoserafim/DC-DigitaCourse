# Hospedagem temporária — Render

Receita para publicar o DigitaCourse em URLs públicas sem depender da máquina local. O ambiente usa o plano **free** do Render:

| Parte | Serviço no Render | Plano |
| --- | --- | --- |
| Front-end React + Vite | Static Site | free |
| API Spring Boot | Web Service com Docker | free |
| PostgreSQL | Render Postgres (versão 17) | free |

> **Não é ambiente de produção.** É uma demonstração temporária: sem backup, sem SLA, com banco expirando em 30 dias e API hibernando por inatividade.

---

## 1. Limites que importam

| Limite | Efeito |
| --- | --- |
| API dorme após 15 min sem tráfego | A primeira requisição depois disso pode levar cerca de 1 minuto |
| Postgres free expira 30 dias após a criação | Depois há 14 dias de carência para upgrade; passado isso, o banco e os dados são apagados |
| 512 MB de RAM na API | O `render.yaml` limita a heap da JVM a 256 MB |
| Um banco free por workspace | Suficiente para esta demo |
| Sem backup no Postgres free | Não use como fonte única de dados importantes |
| Site estático não dorme | A landing e o app carregam rápido; só a API pode acordar devagar |

O plano free não cobra pelo uso, mas confirme as condições atuais no painel do Render antes de criar os recursos.

---

## 2. Antes de começar

1. O repositório precisa estar no GitHub com os arquivos `render.yaml`, `backend/Dockerfile` e as alterações de `application.yml`/`application-prod.yml`.
2. Crie uma conta em [render.com](https://render.com) e conecte o GitHub.
3. Não é necessário Docker, Maven ou PostgreSQL na sua máquina para o deploy.

O Render lê o `render.yaml` da raiz do repositório e cria os três recursos de uma vez.

---

## 3. Passo a passo

1. No painel do Render, clique em **New +** → **Blueprint**.
2. Conecte o GitHub e selecione o repositório `DC-DigitaCourse`.
3. Confirme a branch `main` e dê um nome ao Blueprint, por exemplo `digitacourse`.
4. Clique em **Apply**. O Render vai:
   - criar o banco `digitacourse-db`;
   - construir a imagem Docker da API e rodar as migrations do Flyway;
   - construir o front-end e publicar o `dist` como site estático.
5. Acompanhe os logs. A primeira build da API baixa as dependências Maven e pode levar alguns minutos.
6. Quando os dois serviços estiverem **Live**, abra:
   - API: `https://digitacourse-api.onrender.com/api/health`
   - Site: `https://digitacourse-web.onrender.com`
7. No site, clique em **Entrar com conta de demonstração**. A demo está habilitada por opt-in explícito (`DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true`) e a conta é criada na inicialização da API.

### Se as URLs forem diferentes

O Render usa o nome do serviço no endereço. Se `digitacourse-api` ou `digitacourse-web` já estiverem em uso, o painel pode mostrar URLs com sufixo.

Nesse caso, ajuste os dois valores no `render.yaml`:

```yaml
# API
- key: DIGITACOURSE_CORS_ALLOWED_ORIGINS
  value: https://SUA-URL-DO-FRONT.onrender.com
- key: DIGITACOURSE_APP_BASE_URL
  value: https://SUA-URL-DO-FRONT.onrender.com

# Site estático
- key: VITE_API_URL
  value: https://SUA-URL-DA-API.onrender.com/api
```

Em produção o CORS não aceita `localhost`, `127.0.0.1` nem `*`; o validador recusa a inicialização. Depois faça commit e push. O Render sincroniza o Blueprint e refaz o deploy. A URL do front-end entra **sem barra no final**.

---

## 4. Como validar

| Verificação | O que esperar |
| --- | --- |
| `GET /api/health` | `{"status":"ok","database":"postgresql","service":"digitacourse-api"}` |
| Login pela conta demo | Painel com trilhas, progresso e notificações |
| Praticar uma lição e recarregar | O resultado continua no painel |
| Abrir uma rota funda, como `/app/progresso`, e recarregar | O Render devolve `index.html` e o React Router assume |
| DevTools → Network | As chamadas vão para `https://...onrender.com/api`, com 200/201 |

Se a API estiver dormindo, a primeira chamada pode demorar. Abra o `/api/health` alguns minutos antes da banca para aquecer.

---

## 5. Segurança e limites assumidos

- **HTTPS** é fornecido pelo Render nos dois serviços.
- **Perfil `prod`** ativa a validação de configuração e falha rápido se faltar segredo, banco, CORS ou URL pública.
- **CORS** fica restrito à URL do site estático; não usa `localhost` nem `*`.
- **JWT** usa um segredo aleatório gerado pelo Render (`generateValue: true`), não o valor de desenvolvimento.
- **Banco** recebe host, porta, nome, usuário e senha por variáveis ligadas ao recurso `digitacourse-db`; nada fica no repositório.
- **Demo** fica desabilitada por padrão em produção. O Blueprint habilita com `DIGITACOURSE_DEMO_ENABLED=true` e `DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true` apenas para a avaliação; remova o opt-in ao encerrar.
- **E-mails** ficam em modo `log` nesta demo; nenhuma mensagem real é enviada. Para envio real, configure SMTP e remova o modo `log`.
- **Sessão** usa access curto, refresh rotativo e revogação no servidor; o token continua no `localStorage`, com a dívida residual de XSS documentada.
- **Rate limiting** por IP e por conta está ativo; os contadores são locais à instância.
- **Swagger/OpenAPI** fica desabilitado em produção.
- **Sem admin, observabilidade completa ou backup automatizado** — esses itens pertencem às próximas entregas.

---

## 6. Aquecer antes da apresentação

O jeito mais simples é abrir `https://digitacourse-api.onrender.com/api/health` no navegador 2 ou 3 minutos antes. Se quiser manter a API acordada durante a banca, recarregue essa aba a cada 10 minutos ou use um monitor externo de uptime.

Não configure um ping 24/7 sem necessidade: o plano free tem 750 horas de instância por mês, e um serviço sempre ligado consome quase todas.

---

## 7. Remover depois

No painel do Render:

1. Abra o Blueprint `digitacourse`.
2. Exclua os serviços `digitacourse-web` e `digitacourse-api`.
3. Exclua o banco `digitacourse-db`.

O banco free também expira sozinho em 30 dias, mas excluir explicitamente evita deixar recursos parados.

---

## 8. Problemas comuns

| Problema | Causa provável | Ação |
| --- | --- | --- |
| Build da API falha no Maven | Dependência ou plugin não resolveu | Veja o log do build; confirme que o `pom.xml` e `src/` foram copiados e que o Maven consegue acessar o Central |
| Site abre, mas login dá erro de CORS | Origem diferente da configurada | Atualize `DIGITACOURSE_CORS_ALLOWED_ORIGINS` com a URL exata do site, sem barra final |
| Front-end chama `localhost:8080` | `VITE_API_URL` ausente ou errada | Corrija no Blueprint e force um novo deploy do site (a variável é de build) |
| `npm ci` falha | `package-lock.json` desatualizado | Rode `npm install` em `frontend/`, commite o lock e faça push |
| 502 ou timeout na primeira chamada | API hibernando | Aguarde cerca de 1 minuto e recarregue |
| API não conecta no banco | API e banco em regiões diferentes | Recrie os dois na mesma região |
| Banco expirou | 30 dias de plano free | Faça upgrade ou crie outro banco e reaplique as migrations |
| Rota interna dá 404 ao recarregar | Rewrite de SPA ausente | Confirme a regra `/*` → `/index.html` no serviço estático |

---

## 9. Alternativas

| Opção | Quando faz sentido | Custo/atrito |
| --- | --- | --- |
| **Render** (esta receita) | Quer uma URL pública rápida, com front, API e banco no mesmo lugar | Free; banco expira em 30 dias; API hiberna |
| **Railway** | Quer trial de 30 dias sem hibernar e aceita 3 serviços | US$ 5 de crédito no trial; depois plano free de US$ 1/mês |
| **Vercel/Netlify + Render** | Quer um front muito rápido e domínio próprio | Mais um painel e CORS entre origens |
| **Fly.io/Koyeb** | Quer container sempre ligado | Pedem cartão; mais configuração |
| **PDF da apresentação** | A rede ou a API falharam na hora | Sempre funciona; é o plano B |

---

## 10. Referências

- [Render — plano free](https://render.com/docs/free)
- [Render — Blueprint YAML](https://render.com/docs/blueprint-spec)
- [Render — static sites e SPA](https://render.com/docs/redirects-rewrites)
- [Render — Docker](https://render.com/docs/docker)
- [`render.yaml`](../render.yaml)
- [`backend/Dockerfile`](../backend/Dockerfile)
