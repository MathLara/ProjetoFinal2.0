# Projeto Final — E-commerce (PW45S)

E-commerce do semestre passado, com as aulas da disciplina aplicadas e uma área administrativa para tratar os pedidos.

```
server/    API REST (Spring Boot 4, Java 21, Maven)
client/    Front-end (React, Vite, TypeScript, PrimeReact)
pyscript/  Exemplos da aula 12 (independentes do resto)
```

## Como rodar

Programas necessários: Java 21, Node 22 e Docker Desktop (aberto).

**API**, na pasta `server`:

```
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

No Windows, use `mvnw.cmd` no lugar de `./mvnw`. O perfil `local` usa um H2 em memória (modo PostgreSQL) e o Flyway cria as tabelas e carrega os dados de exemplo. Ele também sobe o `server/compose.yaml` (Grafana, RustFS e Mailpit), por isso o Docker precisa estar aberto.

**Client**, na pasta `client`:

```
npm install
npm run dev
```

Abre em `http://localhost:5173` e usa a API em `http://localhost:8080` (ou o valor de `VITE_API_URL`).

| O quê | Endereço |
|---|---|
| Swagger | http://localhost:8080/swagger-ui/index.html |
| E-mails enviados pela API (Mailpit) | http://localhost:8025 |
| Console do RustFS | http://localhost:9001 (`rustfsadmin` / `rustfsadmin`) |
| Grafana | http://localhost:3000 (`admin` / `admin`) |

### Tudo em contêineres

Na raiz do projeto:

```
copy .env.example .env
docker compose up -d --build
```

Antes, preencha no `.env` ao menos `POSTGRES_PASSWORD` e `STORAGE_SECRET_KEY`. O compose sobe PostgreSQL, RustFS, Mailpit, API e client, e o banco já vem com os dados de exemplo.

- Client: http://localhost:8100
- API: http://localhost:8080
- Mailpit: http://localhost:8025

Para parar, `docker compose down` (com `-v` apaga o banco). O `docker-compose.traefik.yml` e o `Jenkinsfile` são só referência de publicação em servidor e não foram testados.

## Usuários de exemplo

A senha de todos é `Senha123`.

| E-mail | Perfil |
|---|---|
| admin@loja.com.br | Administrador |
| operador@loja.com.br | Operador |
| visualizador@loja.com.br | Visualizador |
| maria@cliente.com.br, joao@cliente.com.br, ana@cliente.com.br, carlos@cliente.com.br | Cliente |
| pendente@loja.com.br | inativo e sem perfil, para testar a ativação |

## Área administrativa

**Perfis.** Administrador faz tudo (inclusive usuários, produtos e categorias). Operador consulta pedidos e dashboard, altera o status e anexa documentos. Visualizador só consulta. Cliente compra e acompanha os próprios pedidos.

**Cadastro e login.** O login é pelo e-mail. Quem se cadastra (com senha ou pelo Google) fica inativo e sem perfil até um administrador atribuir o perfil e ativar a conta, em Administração → Usuários. Nesse momento o usuário recebe um e-mail. Conta inativa recebe 403 (`CONTA_INATIVA`) e senha errada, 401.

**Pedidos.** O ciclo é `AGUARDANDO_PAGAMENTO → PAGO → EM_SEPARACAO → EM_TRANSPORTE → ENTREGUE`, e o cancelamento só é possível antes do transporte. Ao alterar o status, a API valida a transição, grava o histórico (quem, quando, de/para e observação interna), registra em `logs/auditoria.log` e avisa o cliente por e-mail. Para enviar ao transporte é obrigatório ter a nota fiscal em PDF anexada, e nessa etapa dá para informar o código de rastreio.

A lista de pedidos tem paginação, ordenação e filtros (situação, cliente e período) feitos no servidor. O dashboard mostra a quantidade de pedidos por situação, as vendas dos últimos 12 meses e o ticket médio.

**Anexos.** PDF, JPEG ou PNG de até 5 MB. O tipo é conferido pelo conteúdo do arquivo e o nome gravado é gerado pela API.

**Opcionais implementados:** e-mail ao ativar a conta (RF13) e observação interna com código de rastreio (RF15).

| Endpoint | Perfis |
|---|---|
| `GET /admin/dashboard` | todos os administrativos |
| `GET /admin/pedidos`, `GET /admin/pedidos/{id}` e seus documentos | todos os administrativos |
| `PUT /admin/pedidos/{id}/status` | Administrador, Operador |
| `POST /admin/pedidos/{id}/documentos` | Administrador, Operador |
| `GET /admin/usuarios`, `PUT /admin/usuarios/{id}/ativo`, `PUT /admin/usuarios/{id}/perfil` | Administrador |

Os erros seguem um formato único: 400 validação, 403 sem permissão, 404, 409 conflito, 413 arquivo grande e 422 regra de negócio (transição inválida ou falta de nota fiscal).

## Banco de dados

O esquema é versionado com o Flyway. `V1__schema.sql` cria as tabelas e `V2__dados_exemplo.sql` insere os dados de exemplo (8 usuários, 8 produtos e 26 pedidos em todas as situações, com histórico). O `V2` só é carregado no perfil `local` e no `docker-compose.yml`, por meio de `SPRING_FLYWAY_LOCATIONS`.

Fora do perfil `local` a API usa PostgreSQL, configurado por `DB_URL`, `DB_USER` e `DB_PASSWORD`. Use um banco vazio, porque o Flyway cria as tabelas.

## Aulas

- **1 a 3:** Swagger, permissões de usuário e rotas por perfil no client.
- **4 e 5:** login com o Google. Informe o Client ID em `client/.env` (`VITE_GOOGLE_CLIENT_ID`) e no server (`GOOGLE_CLIENT_ID`). A API valida o ID Token em `POST /auth-social`.
- **6 e 7:** upload da imagem do produto no RustFS (compatível com S3), em Administração → Produtos. O bucket é `commons`.
- **9:** logs, métricas e traces com OpenTelemetry e Grafana, só no perfil `local`. Para gerar dados, chame `/slow` e `/greet/seunome`. O dashboard está na pasta Aula09.
- **10:** IA com Spring AI e Ollama local. Instale o Ollama, rode `ollama pull llama3.2` e use o menu Inteligência Artificial. Sem o Ollama, a API sobe normalmente e esses endpoints respondem 503. OpenAI e DeepSeek não foram usados.
- **11:** Dockerfiles do server e do client e o `docker-compose.yml`.
- **12:** exemplos de PyScript. Na pasta `pyscript`, rode `python -m http.server 8090` e abra http://localhost:8090.

## Testes

Na pasta `server`: `./mvnw test`. São 84 testes, com perfil `test` (H2 vazio), sem Docker. Cobrem cadastro e login, perfis e permissões, o ciclo dos pedidos, os anexos, o dashboard e os dados de exemplo.
