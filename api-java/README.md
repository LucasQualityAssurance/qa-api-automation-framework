# api-java

Automação de testes da API [Swagger Petstore (OpenAPI 3.0)](https://github.com/swagger-api/swagger-petstore),
100% em Java e sem BDD, com foco em cenários detalhados de **GET, PUT e DELETE**.

## Stack

| Ferramenta            | Uso                                                     |
|-----------------------|---------------------------------------------------------|
| Java 21               | linguagem (models em `record`)                          |
| REST Assured 5        | cliente HTTP e validação de respostas                   |
| JUnit 5               | execução, tags e execução paralela por classe           |
| AssertJ               | asserts fluentes e `SoftAssertions`                     |
| JSON Schema Validator | validação de contrato das respostas                     |
| Datafaker             | massa de dados (pt-BR)                                  |
| SLF4J + Logback       | logs em console e arquivo                               |
| Allure                | relatório com etapas, request/response e categorias     |

## Estrutura

```
src/
├── main/java/br/com/petstore/
│   ├── config/        # ConfigManager: lê o ambiente (-Denv) e expõe URL e timeout
│   ├── constants/     # Endpoints, Headers e Messages extraídos do contrato/código da API
│   ├── filters/       # RestLoggingFilter: log de request/response com mascaramento de dados sensíveis
│   ├── specs/         # RequestSpecs / ResponseSpecs reutilizáveis (status + SLA de tempo)
│   ├── clients/       # BaseClient + PetClient, StoreClient, UserClient
│   └── models/
│       ├── enums/     # PetStatus, OrderStatus
│       ├── request/   # Pet, Category, Tag, Order, User
│       └── response/  # ApiErrorResponse
└── test/
    ├── java/br/com/petstore/
    │   ├── base/        # BaseTest: clients, etapas e limpeza automática da massa no teardown
    │   ├── extensions/  # logs do ciclo de vida, health check da API e metadados do Allure
    │   ├── factory/     # massa de dados com IDs únicos (Datafaker)
    │   └── tests/       # pet, store, user
    └── resources/
        ├── environments/            # dev, hml, prod
        ├── allure/categories.json   # classificação das falhas no relatório
        ├── schemas/                 # JSON Schemas derivados do openapi.yaml
        ├── logback-test.xml         # configuração de log
        ├── junit-platform.properties
        └── allure.properties
```

## Arquitetura

```
Teste (PetTest, StoreTest, UserTest)
  │  etapas + asserts (SoftAssertions, JSON Schema)
  ▼
Client (PetClient, StoreClient, UserClient)     ← apenas chamadas HTTP, sem asserts
  │
  ▼
RequestSpecs ─► RestLoggingFilter ─► AllureRestAssured ─► API
                (log SLF4J)          (anexo no relatório)
```

- **Clients** encapsulam rotas e parâmetros. Os testes nunca montam URL.
- **ResponseSpecs** centralizam o status esperado e o SLA de tempo de resposta (`timeout.ms` do ambiente).
- **BaseTest** registra a massa criada em cada teste e a remove no `@AfterEach`, inclusive quando o teste falha.
- **IDs únicos** (`IdGenerator`) evitam colisão com os dados pré-carregados do Petstore e permitem execução paralela.

## Pré-requisitos

- Java 21
- Maven 3.9+
- Petstore rodando localmente na porta 8080 (ambiente `dev`). Escolha uma opção:

**Opção 1 - sem Docker (Java + Maven)**, em um terminal separado, que deve ficar aberto:

```bash
git clone https://github.com/swagger-api/swagger-petstore.git
cd swagger-petstore
mvn package jetty:run
```

Aguarde o log `Started Server` e confirme em http://localhost:8080/api/v3/pet/1.

**Opção 2 - com Docker:**

```bash
docker run -d --name petstore -p 8080:8080 swaggerapi/petstore3:unstable
```

> Se a API não estiver no ar, a execução é interrompida logo no início com a mensagem
> `API indisponivel em http://localhost:8080`, em vez de gerar um erro de conexão por teste.
>
> A instância pública (`hml`/`prod`) tem estado compartilhado e costuma retornar HTTP 500
> em operações de escrita de pet e user. Use o ambiente `dev` como padrão.

## Executar

```bash
mvn clean test                       # ambiente dev (localhost:8080)
mvn clean test -Denv=hml             # instância pública
mvn clean test -Dgroups=smoke        # apenas smoke
mvn clean test -Dgroups=regressao    # apenas regressão
mvn clean test -Dtest=PetTest        # uma classe
mvn clean test -Dlog.level=DEBUG     # inclui headers das requisições no log
```

Qualquer chave do arquivo de ambiente pode ser sobrescrita: `-Dbase.url=http://host:porta`.

## Tags

| Tag         | Uso                                       |
|-------------|-------------------------------------------|
| `smoke`     | fluxos principais, execução rápida        |
| `regressao` | cenários negativos e de borda             |

## Cobertura

13 testes. Cada um é dividido em etapas (log + step no Allure) e agrupa as validações com
`SoftAssertions`: status HTTP, Content-Type, SLA de tempo, JSON Schema e o valor de cada campo.

| Classe      | Teste                                 | O que é validado                                                                                       |
|-------------|---------------------------------------|--------------------------------------------------------------------------------------------------------|
| `PetTest`   | GET - consulta por ID, status e tag   | contrato e todos os campos; findByStatus só traz o status filtrado; findByTags traz só o pet criado     |
|             | GET - consultas inválidas             | ID inexistente (404), ID não numérico (400), status fora do enum (400)                                  |
|             | PUT - atualização completa            | nome, categoria, fotos, tags e status; resposta do PUT; persistência via GET; troca de status na busca   |
|             | PUT - pet inexistente                 | 404 e o PUT não cria o registro                                                                         |
|             | DELETE - remoção completa             | 200 + mensagem; GET 404; some do findByStatus/findByTags; PUT pós-remoção 404; DELETE idempotente        |
| `UserTest`  | GET - consulta + login/logout         | contrato e todos os campos; login com headers X-Rate-Limit/X-Expires-After; logout                      |
|             | GET - usuário inexistente             | 404 + mensagem                                                                                          |
|             | PUT - atualização completa            | firstName, lastName, email, password, phone, userStatus; id/username preservados                        |
|             | PUT - usuário inexistente             | 404 e o PUT não cria o registro                                                                         |
|             | DELETE - remoção completa             | 200; GET 404; PUT pós-remoção 404; DELETE idempotente                                                   |
| `StoreTest` | GET - consulta de pedido + inventário | contrato e todos os campos; inventário soma a quantidade do pedido                                      |
|             | GET - consultas inválidas             | ID inexistente (404), ID não numérico (400)                                                             |
|             | DELETE - remoção completa             | 200; GET 404; quantidade sai do inventário; DELETE idempotente                                          |

O recurso `/store` não possui PUT no contrato da API.
Ainda não coberto: `POST /pet/{petId}/uploadImage`.

## Logs

- **Console**: acompanhamento em tempo real.
- **Arquivo**: `target/logs/execucao.log`, sobrescrito a cada execução.
- Cada linha traz o nome do teste (MDC), o que permite rastrear a execução paralela.
- Ciclo de vida de cada teste: início, etapas, resultado (sucesso, falha ou abortado) e duração.
- Request e response registrados com método, URL, corpo, status e tempo.
- Campos sensíveis (`password`, `api_key`, `Authorization`) são mascarados.

Exemplo:

```
INFO  [deveRemoverUsuario] Execucao - INICIO  -> DELETE - Deve remover o usuario e impedir consulta e atualizacao posteriores
INFO  [deveRemoverUsuario] UserTest - ETAPA -> DELETE /user/{username} retorna 200
INFO  [deveRemoverUsuario] RestLoggingFilter - >>> DELETE http://localhost:8080/api/v3/user/qa_user_8780989230
INFO  [deveRemoverUsuario] RestLoggingFilter - <<< Status: 200 | Tempo: 90 ms
INFO  [deveRemoverUsuario] UserTest - ETAPA -> GET /user/{username} retorna 404 apos a remocao
INFO  [deveRemoverUsuario] RestLoggingFilter - <<< Status: 404 | Tempo: 42 ms
INFO  [deveRemoverUsuario] RestLoggingFilter - <<< Body: User not found
INFO  [deveRemoverUsuario] Execucao - SUCESSO -> DELETE - Deve remover o usuario e impedir consulta e atualizacao posteriores (2699 ms)
```

## Relatório Allure

```bash
mvn clean test                # executa e grava os resultados em target/allure-results
mvn allure:report             # gera o HTML em target/site/allure-maven-plugin
mvn allure:serve              # gera e abre direto no navegador (servidor temporário)
```

> O HTML precisa ser servido por HTTP. Abrir o `index.html` direto pelo explorador mostra a página vazia.
> Para abrir um relatório já gerado: `.allure/allure-2.32.0/bin/allure open target/site/allure-maven-plugin`.

O relatório traz:

- **Overview / Behaviors**: testes organizados por Epic > Feature (Pet, Store, User) > Story (GET, PUT, DELETE).
- **Etapas** de cada teste, com request e response anexados em cada chamada HTTP.
- **Environment**: ambiente, URL base, timeout, versão do Java e SO da execução.
- **Categories**: falhas classificadas por tipo (API indisponível, 5xx, status inesperado, contrato, SLA, dados).

Para manter o gráfico de tendência entre execuções, rode `mvn test` sem `clean`.

## Como adicionar um novo teste

1. Se a rota for nova, adicione-a em `constants/Endpoints` e crie o método no client do recurso.
2. Crie (ou reutilize) a massa em `factory/`, sempre com `IdGenerator.novoId()`.
3. Na classe de teste (que estende `BaseTest`):
   - registre a massa criada com `registrarPet` / `registrarPedido` / `registrarUsuario`;
   - organize o fluxo com `etapa(...)` / `etapaComRetorno(...)`;
   - valide a resposta com `ResponseSpecs` + JSON Schema, e os campos com `SoftAssertions`;
   - anote com `@DisplayName` em português, `@Tag`, `@Story` e `@Severity`.
