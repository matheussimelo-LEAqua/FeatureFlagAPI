# AGENTS.md — Feature Flag API (FF)

## Sobre o Projeto
API REST de Motor de Feature Flags (FF) para desacoplar deploy de release: permite criar flags, ligar/desligar funcionalidades em produção (kill switch), liberar acesso por lista VIP e fazer rollout progressivo determinístico por percentual, com auditoria de alterações.

## Estrutura do Repositório
- `backend/`: Aplicação Java 21+ / Spring Boot 4 (Maven). **Todos os comandos Maven (`mvn compile`, `mvn test-compile`, `mvn test`) devem ser executados dentro da pasta `backend/`.**
- `docs/`: Documentação complementar, diagramas e anotações de arquitetura.
- `README.md`: Visão geral do projeto na raiz.

## Padrões de Código
Siga estritamente a skill global `spring-meu-padrao` (Java 21+, Spring Boot 4 / Jackson 3, arquitetura em camadas, `record` para DTOs, `@RequiredArgsConstructor` em `src/main`, `GlobalExceptionHandler`, Swagger/OpenAPI sem status não documentados, testes JUnit 5/Mockito/MockMvc e Conventional Commits em português).

## Regras de Domínio (FF)
- **Entidades:** `FeatureFlag` (chave slug única `^[a-z0-9-]+$`, `ativa`, `percentualRollout` de `0` a `100`, `usuariosVip`) e `HistoricoAlteracao` (`@ManyToOne` para `FeatureFlag`, registrando estado antes/depois em toda criação e atualização na mesma transação).
- **Motor de Avaliação (`service/calculos/AvaliadorFeatureFlag`):** classe Java pura (sem Spring/banco) avaliando exatamente nesta ordem:
  1. `ativa == false` -> `false` (`FLAG_DESATIVADA`)
  2. `usuarioId` em `usuariosVip` -> `true` (`USUARIO_VIP`)
  3. `percentualRollout == 0` -> `false` (`ROLLOUT_ZERO`)
  4. `percentualRollout == 100` -> `true` (`ROLLOUT_TOTAL`)
  5. Hash determinístico de `"chave:usuarioId"` mapeado para bucket `0..99`: `bucket < percentualRollout` -> `true` (`ROLLOUT_PERCENTUAL`), senão `false` (`FORA_DO_ROLLOUT`).
- **Banco local padrão:** PostgreSQL (`feature_flag_db`), sempre configurado via variáveis de ambiente com fallback no `application.properties`.