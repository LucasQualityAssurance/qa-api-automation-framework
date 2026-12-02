# api-java

Automação de testes da API [Swagger Petstore (OpenAPI 3.0)](https://github.com/swagger-api/swagger-petstore),
100% em Java e sem BDD, com foco em cenários detalhados de **GET, PUT e DELETE**.

Faz parte do [QA API Automation Framework](../README.md). Os mesmos fluxos em BDD estão em
[`api-java-cucumber`](../api-java-cucumber).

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

Para desligar: `Ctrl+C` no terminal do servidor (opção 1) ou `docker rm -f petstore` (opção 2).

> Se a API não estiver no ar, a execução é interrompida logo no início com a mensagem
> `API indisponivel em http://localhost:8080`, em vez de gerar um erro de conexão por teste.
>
> A instância pública (`hml`/`prod`) tem estado compartilhado e costuma retornar HTTP 500
> em operações de escrita de pet e user. Use o ambiente `dev` como padrão.

## Primeira execução (passo a passo)

1. Confira o ambiente: `java -version` e `mvn -version` devem mostrar o **Java 21**.
2. Ligue o Petstore (opção 1 ou 2 acima) e confirme que http://localhost:8080/api/v3/pet/1 retorna um JSON.
3. Em outro terminal, entre nesta pasta: `cd qa-api-automation-framework/api-java`.
4. Rode os testes: `mvn clean test`.
5. Confira o resumo no fim do console. O esperado é algo como:
   ```
   [INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
   [INFO] BUILD SUCCESS
   ```
6. Abra o relatório: `mvn allure:serve`.
7. Se algo falhar, veja o log em `target/logs/execucao.log` e a seção [Solução de problemas](#solução-de-problemas).

Pelo IntelliJ: clique com o botão direito em uma classe de `tests/` (ou na pasta `src/test/java`) > **Run**,
ou use a aba **Maven** > **Lifecycle** > `test`. O Petstore precisa estar no ar.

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

## CI

- [`ci.yml`](../.github/workflows/ci.yml): roda este módulo a cada `push`/`pull_request` na `main`, junto com o `api-java-cucumber`.
  O relatório Allure da última execução na `main` fica publicado em
  https://lucasqualityassurance.github.io/qa-api-automation-framework/api-java/.
- [`api-java.yml`](../.github/workflows/api-java.yml): pipeline dedicado, em stand-by. Roda manualmente pela aba
  **Actions** (escolha de ambiente e tag `smoke`/`regressao`) ou chamado por outro workflow:

  ```yaml
  jobs:
    api-java:
      uses: ./.github/workflows/api-java.yml
      with:
        env: dev
        groups: smoke
  ```

  Gera um resumo da execução (total, aprovados, falhas, ignorados e duração) e publica como artefatos
  o relatório Allure, os resultados brutos, os logs e os relatórios do Surefire.

## Anatomia de um teste

Trecho real do `PetTest` (com comentários explicativos), mostrando o padrão seguido por todos os testes:

```java
@Test
@org.junit.jupiter.api.Tag("regressao")             // filtro: -Dgroups=regressao (nome completo para não conflitar com o model Tag do pet)
@Story("GET - Consulta de pet")                     // agrupamento no Allure
@Severity(SeverityLevel.NORMAL)                     // severidade no Allure
@DisplayName("GET - Deve rejeitar consultas invalidas com 404 e 400")
void deveRejeitarConsultasInvalidas() {
    etapa("GET /pet/{petId} com ID inexistente retorna 404", () -> {   // vira um step no Allure e uma linha no log
        String corpo = petClient.buscarPorId(IdGenerator.idInexistente())  // client: sem URL montada no teste
                .then().spec(ResponseSpecs.notFound())                     // status esperado + SLA de tempo
                .extract().asString();
        assertThat(corpo).contains(Messages.PET_NOT_FOUND);                // mensagem da API centralizada em constants
    });
}
```

## Como adicionar um novo teste

1. **Rota**: se a rota for nova, adicione-a em `constants/Endpoints` e crie o método no client do recurso
   (`PetClient`, `StoreClient` ou `UserClient`). O client só faz a chamada HTTP, sem asserts.
2. **Massa**: crie (ou reutilize) o método em `factory/`, sempre com `IdGenerator.novoId()` para não colidir
   com outros testes nem com os dados pré-carregados.
3. **Teste**: na classe do recurso (que estende `BaseTest`):
   - registre a massa criada com `registrarPet` / `registrarPedido` / `registrarUsuario`, para que seja removida
     no fim do teste mesmo se ele falhar;
   - organize o fluxo com `etapa(...)` (sem retorno) ou `etapaComRetorno(...)` (quando a etapa devolve um valor);
   - valide status e tempo com `ResponseSpecs`, o contrato com JSON Schema e os campos com `SoftAssertions`
     (assim todas as divergências aparecem de uma vez, e não só a primeira);
   - anote com `@DisplayName` em português, `@Tag` (`smoke` ou `regressao`), `@Story` e `@Severity`.
4. **Schema**: se a resposta tiver um formato novo, adicione o JSON Schema em `src/test/resources/schemas/`.
5. **Validação**: rode só a classe (`mvn clean test -Dtest=PetTest`) e confira o log e o Allure.

## Solução de problemas

| Sintoma | Causa | Solução |
|---|---|---|
| `API indisponivel em http://localhost:8080` | o Petstore não está ligado | ligue o Petstore (ver [Pré-requisitos](#pré-requisitos)) |
| Muitas falhas com HTTP 500 em `-Denv=hml` | instabilidade da instância pública | use o ambiente `dev` |
| Porta 8080 ocupada ao ligar o Petstore | já existe um servidor rodando | encerre o processo da porta 8080 ([como fazer](../README.md#6-desligar-o-petstore)) |
| `release version 21 not supported` | o Maven está usando outro Java | ajuste o `JAVA_HOME` para o JDK 21 |
| Falha por SLA de tempo | máquina ou rede lenta | aumente o limite com `-Dtimeout.ms=30000` |
| Relatório Allure vazio | `index.html` aberto direto pelo explorador | use `mvn allure:serve` |

Mais casos no [README principal](../README.md#solução-de-problemas).
