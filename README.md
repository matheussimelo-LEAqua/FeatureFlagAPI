# FlagControl

Sistema full-stack de gerenciamento e avaliação de Feature Flags construído com Java 21, Spring Boot 3, PostgreSQL e Angular.

O projeto permite ativar ou desativar funcionalidades em tempo de execução sem realizar novo deploy na aplicação cliente. Além do controle binário (Kill Switch), a API realiza liberação gradual por percentual (rollout determinístico via SHA-256), direcionamento prioritário para usuários VIP e registro de histórico de alterações em formato JSON.

## Demonstração

https://github.com/user-attachments/assets/6af58d96-a016-46cd-9fbb-463dfdbe3079

<!-- URL pública da aplicação: será adicionada após o deploy -->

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
* Java 21
* Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
* Hibernate e PostgreSQL
* Springdoc OpenAPI (Swagger UI)
* Maven
* JUnit 5 e Mockito (44 testes automatizados cobrindo cálculo de avaliação, camada de serviço e controller)

**Frontend (`frontend/`)**
* Angular (Standalone Components, Router e HttpClient)
* TypeScript em modo estrito
* Tailwind CSS
* Node.js 24 LTS

**Cliente de demonstração (`democlient/`)**
* HTML, CSS e JavaScript puro simulando um aplicativo externo (`MiniDelivery`) que consulta o endpoint de avaliação com timeout e fallback seguro (fail-safe).

## Endpoints da API

Base URL local: `http://localhost:8080/api/feature-flags`
Documentação interativa (Swagger): `http://localhost:8080/swagger-ui.html`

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
├── backend/       # API REST em Java 21 + Spring Boot 3 + testes JUnit/Mockito
├── frontend/      # Painel administrativo FlagControl em Angular + Tailwind CSS
└── democlient/    # Aplicação cliente de demonstração (MiniDelivery) com fail-safe
```

## Como executar localmente

### Pré-requisitos
* Java 21 (JDK)
* PostgreSQL rodando localmente
* Node.js 24 LTS e npm
* Python 3 (opcional, apenas para servir o cliente de demonstração)

### 1. Backend
Configure a URL, usuário e senha do PostgreSQL em `backend/src/main/resources/application.properties` e execute:

```bash
cd backend
./mvnw spring-boot:run
```

Para rodar os testes automatizados:

```bash
cd backend
./mvnw test
```

### 2. Frontend
Em outro terminal:

```bash
cd frontend
npm install
npm start
```

O painel ficará disponível em `http://localhost:4200`.

### 3. Cliente de demonstração (MiniDelivery)
Com o backend ativo, suba um servidor local na porta `5500` (origem já liberada no `CorsConfig`):

```bash
python3 -m http.server 5500 -d democlient
```

Acesse `http://localhost:5500/democlient.html` lado a lado com o painel para acompanhar as mudanças em tempo real.

## Escopo atual e próximos passos

A versão `1.0` foi modelada como uma ferramenta single-tenant voltada para demonstração técnica e execução local. Para uso real em ambiente de produção, é necessária a adição de uma camada de segurança com Spring Security, autenticação JWT para controle de acesso no painel administrativo e validação por API Key nas requisições ao endpoint de avaliação.

Próximas entregas planejadas:
* **v1.1:** containerização com `backend/Dockerfile` e `docker-compose.yml` (PostgreSQL, backend e frontend) e deploy em ambiente público de demonstração.
* **v2.0 (evolução para produção):** camada de segurança com Spring Security e JWT para o painel administrativo, validação por API Key nas consultas de avaliação e isolamento multi-tenant. Essas camadas ficaram fora do escopo atual de forma intencional, pois representam requisitos específicos de um ambiente produtivo real e não do núcleo de avaliação de flags.
