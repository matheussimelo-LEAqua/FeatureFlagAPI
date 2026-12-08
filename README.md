# FlagControl

Sistema full-stack de gerenciamento e avaliação de Feature Flags construído com Java 21, Spring Boot 3, PostgreSQL e Angular.

O projeto permite ativar ou desativar funcionalidades em tempo de execução sem realizar novo deploy na aplicação cliente. Além do controle binário (Kill Switch), a API realiza liberação gradual por percentual (rollout determinístico via SHA-256), direcionamento prioritário para usuários VIP e registro de histórico de alterações em formato JSON.

## Aplicação em produção

Você pode testar o fluxo completo diretamente no navegador, abrindo o painel e o cliente de demonstração lado a lado:

- **Painel administrativo (FlagControl):** [feature-flag-api-seven.vercel.app](https://feature-flag-api-seven.vercel.app)
- **Cliente de demonstração (MiniDelivery):** [featureflagapi-democlient.vercel.app](https://featureflagapi-democlient.vercel.app)
- **Documentação interativa da API (Swagger UI):** [featureflagapi.onrender.com/swagger-ui.html](https://featureflagapi.onrender.com/swagger-ui.html)

> **Nota sobre o primeiro acesso:** a API está hospedada no plano gratuito do Render e hiberna após 15 minutos de inatividade. Caso o servidor esteja em repouso, a primeira requisição pode levar cerca de 30 a 50 segundos para acordar o container.

## Demonstração

https://github.com/user-attachments/assets/6af58d96-a016-46cd-9fbb-463dfdbe3079

O vídeo acima mostra o painel FlagControl em tela dividida com o cliente de demonstração (`MiniDelivery`), executando:

1. Liberação gradual por percentual e cálculo determinístico de bucket.
2. Liberação direta via lista de usuários VIP mesmo com rollout em 0%.
3. Desativação imediata por Kill Switch.
4. Comportamento fail-safe no cliente caso a API fique indisponível.

## Como funciona a avaliação de uma flag

A API não armazena a base de clientes das aplicações consumidoras. Quando um sistema externo consulta `GET /api/feature-flags/{chave}/avaliacoes?usuarioId={id}`, a classe `AvaliadorFeatureFlag` executa a decisão nesta ordem de prioridade:

1. **Flag inativa:** retorna `habilitada: false` com motivo `FLAG_DESATIVADA`.
2. **Usuário VIP:** se o `usuarioId` estiver na lista de VIPs da flag, retorna `habilitada: true` com motivo `USUARIO_VIP` e `bucket: null`.
3. **Rollout em 0% ou 100%:** resolve diretamente sem precisar calcular hash.
4. **Rollout percentual intermediário:** concatena a chave da flag com o `usuarioId`, aplica hash criptográfico `SHA-256` (`java.security.MessageDigest`) e extrai um número determinístico entre `0` e `99` (bucket). Se `bucket < percentualRollout`, a flag é liberada (`ROLLOUT_PERCENTUAL`); caso contrário, retorna `FORA_DO_ROLLOUT`.

Por usar hash determinístico, o mesmo usuário sempre recebe o mesmo resultado para uma mesma flag sem necessidade de persistência em banco. A combinação da chave com o ID do usuário também evita que o mesmo grupo de usuários caia sempre na mesma faixa de rollout em flags diferentes.

## Auditoria de alterações

Toda criação, edição ou alteração de status grava uma nova entrada imutável na tabela de histórico (`HistoricoAlteracao`), contendo a data da mudança e o retrato em JSON dos campos `estadoAntes` e `estadoDepois`. A serialização utiliza `LinkedHashMap` para preservar a ordem dos atributos e aceitar campos opcionais nulos (como `descricao`).

## Tecnologias utilizadas

**Backend (`backend/`)**
- Java 21
- Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
- Hibernate e PostgreSQL
- Springdoc OpenAPI (Swagger UI)
- Maven
- JUnit 5 e Mockito (44 testes automatizados cobrindo cálculo de avaliação, camada de serviço e controller)

**Frontend (`frontend/`)**
- Angular (Standalone Components, Router e HttpClient)
- TypeScript em modo estrito
- Tailwind CSS
- Nginx (serviço em container Docker) e `vercel.json` (fallback de rotas SPA)
- Node.js 24 LTS

**Cliente de demonstração (`democlient/`)**
- HTML, CSS e JavaScript puro simulando um aplicativo externo (`MiniDelivery`) que consulta o endpoint de avaliação com timeout e fallback seguro (fail-safe).

**Infraestrutura e deploy**
- Docker (builds multi-stage) e Docker Compose para ambiente local reproduzível
- Render (container Docker da API Spring Boot)
- Neon (banco PostgreSQL serverless)
- Vercel (hospedagem do painel Angular e do cliente MiniDelivery)

## Endpoints da API

- **Base URL (produção):** `https://featureflagapi.onrender.com/api/feature-flags`
- **Swagger UI (produção):** `https://featureflagapi.onrender.com/swagger-ui.html`
- **Base URL (local):** `http://localhost:8080/api/feature-flags`

| Método | Rota | Descrição |
| :--- | :--- | :--- |
| `GET` | `/api/feature-flags` | Lista todas as feature flags cadastradas |
| `GET` | `/api/feature-flags/{chave}` | Busca os detalhes de uma flag pela chave |
| `POST` | `/api/feature-flags` | Cria uma nova feature flag |
| `PUT` | `/api/feature-flags/{chave}` | Atualiza status, rollout, descrição opcional e lista de VIPs |
| `PATCH` | `/api/feature-flags/{chave}/ativacao` | Alterna apenas o estado ativo/inativo (Kill Switch) |
| `DELETE` | `/api/feature-flags/{chave}` | Remove uma feature flag |
| `GET` | `/api/feature-flags/{chave}/avaliacoes?usuarioId={id}` | Avalia se a flag está habilitada para o usuário informado |
| `GET` | `/api/feature-flags/{chave}/historico` | Retorna o histórico cronológico de alterações da flag |

## Estrutura do repositório

```text
.
├── backend/            # API REST em Java 21, Spring Boot 3, Dockerfile e testes JUnit/Mockito
├── frontend/           # Painel administrativo FlagControl em Angular, Dockerfile, Nginx e vercel.json
├── democlient/         # Aplicação cliente de demonstração (MiniDelivery) em index.html com fail-safe
└── docker-compose.yml  # Orquestração local (PostgreSQL, backend e frontend)
```

## Variáveis de ambiente (Backend)

| Variável | Descrição | Valor padrão (local) |
| :--- | :--- | :--- |
| `PORT` | Porta HTTP da aplicação | `8080` |
| `DB_URL` | String JDBC de conexão com o PostgreSQL | `jdbc:postgresql://localhost:5432/feature_flag_db` |
| `DB_USER` | Usuário do banco de dados | Obrigatório |
| `DB_PASSWORD` | Senha do banco de dados | Obrigatório |
| `JPA_DDL_AUTO` | Estratégia de schema do Hibernate | `update` |
| `SPRING_JPA_SHOW_SQL` | Exibe queries SQL no console | `true` (`false` em produção) |
| `SPRING_JPA_FORMAT_SQL` | Formata queries SQL no console | `true` (`false` em produção) |
| `APP_CORS_ALLOWED_ORIGINS` | Origens liberadas separadas por vírgula (com protocolo, sem barra no final) | `http://localhost:4200,http://localhost:5500` |

## Como executar localmente

### Opção 1: Com Docker Compose (recomendado)

Pré-requisitos: Docker e Docker Compose instalados.

```bash
git clone [https://github.com/matheussimelo-LEAqua/FeatureFlag.git](https://github.com/matheussimelo-LEAqua/FeatureFlag.git)
cd FeatureFlag
docker compose up --build
```

Com os containers ativos, a API responde em `http://localhost:8080` e o painel em `http://localhost:4200`.

### Opção 2: Execução manual

Pré-requisitos: Java 21 (JDK), PostgreSQL rodando localmente e Node.js 24 LTS com npm.

> **Observação:** para apontar o frontend e o `MiniDelivery` para o seu backend local em vez da API hospedada no Render, ajuste a URL da API em `frontend/src/environments/environment.ts` e em `democlient/index.html` para `http://localhost:8080`.

#### 1. Backend
Defina as variáveis `DB_USER` e `DB_PASSWORD` no ambiente (ou ajuste `backend/src/main/resources/application.properties`) e execute:

```bash
cd backend
./mvnw spring-boot:run
```

Para rodar os testes automatizados:

```bash
cd backend
./mvnw test
```

#### 2. Frontend
Em outro terminal:

```bash
cd frontend
npm install
npm start
```

O painel ficará disponível em `http://localhost:4200`.

#### 3. Cliente de demonstração (MiniDelivery)
Com o backend ativo, sirva a pasta `democlient` na porta `5500` (origem já liberada no `CorsConfig`):

```bash
npx serve -l 5500 democlient
```

Acesse `http://localhost:5500` lado a lado com o painel para acompanhar as mudanças em tempo real.

## Escopo atual e próximos passos

A versão `1.1` entrega a aplicação containerizada com Docker Compose e publicada em ambiente de demonstração na nuvem (Render, Neon e Vercel), mantendo o foco no núcleo de gerenciamento, avaliação determinística e auditoria de feature flags em modelo single-tenant.

Próxima entrega planejada:
- **v2.0 (evolução para produção corporativa):** camada de segurança com Spring Security e JWT para o painel administrativo, validação por API Key nas consultas de avaliação, versionamento de schema com Flyway e isolamento multi-tenant. Essas camadas ficaram fora do escopo atual de forma intencional, pois representam requisitos específicos de um ambiente corporativo real e não do motor de avaliação de flags.
