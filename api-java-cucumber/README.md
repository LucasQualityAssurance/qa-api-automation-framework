# api-java-cucumber

Automação de testes da API [Swagger Petstore (OpenAPI 3.0)](https://github.com/swagger-api/swagger-petstore)
em **BDD** (Cucumber + Gherkin em português), com foco em cenários detalhados de **GET, PUT e DELETE**
e logs completos de cada execução para facilitar a investigação de falhas.

Faz parte do [QA API Automation Framework](../README.md). A versão sem BDD (JUnit 5) está em
[`api-java`](../api-java).

## Stack

| Ferramenta            | Uso                                                          |
|-----------------------|--------------------------------------------------------------|
| Java 21               | linguagem (models em `record`)                               |
| Cucumber 7            | BDD: features em Gherkin (pt), steps e hooks                 |
| JUnit Platform Suite  | runner do Cucumber, execução paralela por cenário            |
| PicoContainer         | injeção do `ScenarioContext` nos steps (um por cenário)      |
| REST Assured 5        | cliente HTTP e validação de respostas                        |
| AssertJ               | asserts fluentes e `SoftAssertions`                          |
| JSON Schema Validator | validação de contrato das respostas                          |
| Datafaker             | massa de dados (pt-BR)                                       |
| SLF4J + Logback       | logs em console, arquivo da execução e arquivo por cenário   |
| Allure                | relatório com passos, request/response, logs e categorias    |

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
    │   ├── runners/   # CucumberRunnerTest (@Suite)
    │   ├── steps/     # CommonSteps, PetSteps, StoreSteps, UserSteps
    │   ├── context/   # ScenarioContext: estado do cenário, última resposta, massa e diagnóstico
    │   ├── hooks/     # @BeforeAll (health check, Allure) e @After (diagnóstico, limpeza, log)
    │   ├── logging/   # ExecutionLogPlugin (log de execução/cenário/passo) e ScenarioLogAppender
    │   ├── support/   # ApiHealthCheck, AllureEnvironment, LogUtils
    │   └── factory/   # massa de dados com IDs únicos (Datafaker)
    └── resources/
        ├── features/                # pet.feature, store.feature, user.feature
        ├── environments/            # dev, hml, prod
        ├── allure/categories.json   # classificação das falhas no relatório
        ├── schemas/                 # JSON Schemas derivados do openapi.yaml
        ├── logback-test.xml         # configuração de log
        ├── junit-platform.properties  # glue, plugins, paralelismo e recursos exclusivos
        └── allure.properties
```

## Arquitetura

```
Feature (Gherkin)  ── Dado / Quando / Entao
  │
  ▼
Steps (PetSteps, StoreSteps, UserSteps, CommonSteps)
  │  "Quando" registra a resposta no ScenarioContext; "Entao" valida (SoftAssertions, JSON Schema)
  ▼
Client (PetClient, StoreClient, UserClient)     ← apenas chamadas HTTP, sem asserts
  │
  ▼
RequestSpecs ─► RestLoggingFilter ─► AllureRestAssured ─► API
                (log SLF4J)          (anexo no relatório)
```

- **Clients** encapsulam rotas e parâmetros. Os steps nunca montam URL.
- **ScenarioContext** é criado a cada cenário (PicoContainer): cenários paralelos nunca compartilham estado.
- **ResponseSpecs** centralizam o status esperado e o SLA de tempo de resposta (`timeout.ms` do ambiente).
- **Hooks** removem a massa criada em cada cenário no `@After`, inclusive quando o cenário falha.
- **IDs únicos** (`IdGenerator`) evitam colisão com os dados pré-carregados do Petstore e permitem execução paralela.
- Cenários de **Store** têm a tag `@inventario` e rodam em sequência entre si, pois comparam quantidades do inventário.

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
> `API indisponivel em http://localhost:8080`, em vez de gerar um erro de conexão por cenário.
> Se ela estiver no ar mas respondendo HTTP 5xx, o log mostra `API DEGRADADA` antes dos cenários.
>
> A instância pública (`hml`/`prod`) tem estado compartilhado e costuma retornar HTTP 500
> em operações de escrita de pet e user. Use o ambiente `dev` como padrão.

## Primeira execução (passo a passo)

1. Confira o ambiente: `java -version` e `mvn -version` devem mostrar o **Java 21**.
2. Ligue o Petstore (opção 1 ou 2 acima) e confirme que http://localhost:8080/api/v3/pet/1 retorna um JSON.
3. Em outro terminal, entre nesta pasta: `cd qa-api-automation-framework/api-java-cucumber`.
4. (Opcional) Valide se todos os passos das features têm implementação, sem chamar a API:
   `mvn test -Dcucumber.execution.dry-run=true`.
5. Rode os cenários: `mvn clean test`.
6. Confira o fechamento da execução no console, que traz o total de cenários aprovados e reprovados:
   ```
   EXECUCAO FINALIZADA em ... ms | Cenarios: 26 | Aprovados: 26 | Reprovados: 0 | Outros: 0
   ```
   Se `Cenarios: 0` aparecer junto com `API indisponivel`, a API não estava no ar (volte ao passo 2).
7. Abra o relatório: `mvn allure:serve`.
8. Se algum cenário falhar, abra o log dele em `target/logs/cenarios/` (o nome começa com `FAILED_`)
   e veja a seção [Solução de problemas](#solução-de-problemas).

## Executar

```bash
mvn clean test                                         # ambiente dev (localhost:8080)
mvn clean test -Denv=hml                               # instância pública
mvn clean test -Dcucumber.filter.tags="@smoke"         # apenas smoke
mvn clean test -Dcucumber.filter.tags="@regressao"     # apenas regressão
mvn clean test -Dcucumber.filter.tags="@pet and @smoke"
mvn clean test -Dcucumber.features=classpath:features/user.feature   # uma feature
mvn clean test -Dlog.level=DEBUG                       # headers das requisições e stack trace das falhas
mvn test -Dcucumber.execution.dry-run=true             # valida se todos os passos têm implementação
```

Qualquer chave do arquivo de ambiente pode ser sobrescrita: `-Dbase.url=http://host:porta`.

Pelo IntelliJ (com o Petstore no ar):

- clique com o botão direito em `runners/CucumberRunnerTest` > **Run** para rodar todos os cenários; ou
- use a aba **Maven** > **Lifecycle** > `test`; ou
- com o plugin **Cucumber for Java** instalado, clique no ícone de execução ao lado de um `Cenario` na feature
  para rodar só aquele cenário.

## Tags

| Tag                                 | Uso                                                        |
|-------------------------------------|------------------------------------------------------------|
| `@smoke`                            | fluxos principais, execução rápida                         |
| `@regressao`                        | cenários negativos e de borda                              |
| `@pet`, `@store`, `@user`           | recurso da API (nível de feature)                          |
| `@inventario`                       | cenários que não podem rodar em paralelo entre si          |
| `@severity=blocker/critical/normal` | severidade exibida no Allure                               |

## Cobertura

26 cenários, migrados dos 13 testes JUnit do módulo `api-java` sem perda de validação. Os testes que
faziam várias verificações independentes viraram cenários próprios (ex.: busca por ID, por status e por tag).

| Feature         | Cenários                                                                                                    |
|-----------------|-------------------------------------------------------------------------------------------------------------|
| `pet.feature`   | GET por ID (contrato e campos), por status, por tag; ID inexistente (404), ID não numérico (400), status inválido (400); PUT completo com persistência e troca de status; PUT inexistente (404, não cria); DELETE completo (404, some do findByStatus/findByTags); PUT pós-remoção (404); DELETE idempotente |
| `store.feature` | GET do pedido (contrato e campos); inventário soma a quantidade do pedido; ID inexistente (404), ID não numérico (400); DELETE completo (404 e quantidade sai do inventário); DELETE idempotente |
| `user.feature`  | GET (contrato e campos); login com headers X-Rate-Limit/X-Expires-After; logout; usuário inexistente (404); PUT completo com persistência; PUT inexistente (404, não cria); DELETE completo; PUT pós-remoção (404); DELETE idempotente |

O recurso `/store` não possui PUT no contrato da API.
Ainda não coberto: `POST /pet/{petId}/uploadImage`.

## Logs

Cada execução gera:

| Onde                                   | Conteúdo                                                                 |
|----------------------------------------|--------------------------------------------------------------------------|
| Console                                | acompanhamento em tempo real                                             |
| `target/logs/execucao.log`             | execução completa, sobrescrito a cada execução                           |
| `target/logs/cenarios/<STATUS>_<feature>-<linha>_<cenario>.log` | log isolado de cada cenário (ex.: `FAILED_pet.feature-38_...log`) |
| Allure / `target/cucumber-report/cucumber.html` | anexos "Log do cenario" e, na falha, "Diagnostico da falha"     |

O que é registrado:

- **Início da execução**: ambiente, URL base, timeout, tags filtradas, Java e SO.
- **Health check**: se a API está acessível e se está respondendo (alerta `API DEGRADADA` em caso de 5xx).
- **Cenário**: início (nome, tags, `arquivo.feature:linha`), resultado (aprovado/reprovado) e duração.
- **Passo**: texto do Gherkin com a linha, resultado, duração e motivo da falha; passos ignorados após uma falha.
- **Massa**: IDs criados (pet, pedido, usuário) e a limpeza ao final.
- **HTTP**: método, URL, corpo, status e tempo de cada request/response (`password` e `api_key` mascarados).
- **Falha**: requisição que falhou, status esperado x recebido, corpo da resposta e diagnóstico do cenário.
- **Fim da execução**: totais e a lista de cenários com falha, cada um com `arquivo:linha` e motivo.

Cada linha traz o cenário no MDC (`[pet.feature:38]`), o que permite filtrar um cenário mesmo na execução paralela.

Exemplo de cenário com falha (execução no ambiente `hml`, em que a instância pública respondeu HTTP 500):

```
INFO  Execucao - CENARIO INICIADO -> Consultar pet com ID inexistente retorna 404
INFO  Execucao -   Local: features/pet.feature:38 | Tags: [@pet, @regressao, @severity=normal]
INFO  Execucao - PASSO -> Quando consulto um pet com ID inexistente (linha 39)
INFO  RestLoggingFilter - >>> GET https://petstore3.swagger.io/api/v3/pet/4089427783579307093
INFO  RestLoggingFilter - <<< Status: 500 | Tempo: 758 ms
INFO  Contexto - Resposta registrada: GET /pet/4089427783579307093 -> HTTP 500 em 745 ms
INFO  Execucao - PASSO OK (765 ms)
INFO  Execucao - PASSO -> Entao o status da resposta deve ser 404 (linha 40)
ERROR Contexto - Status inesperado em 'GET /pet/4089427783579307093': esperado 404 mas recebido 500 | corpo: {...}
ERROR Execucao - PASSO FALHOU -> Entao o status da resposta deve ser 404 (1 ms)
WARN  Execucao - PASSO IGNORADO (passo anterior falhou) -> E o corpo da resposta deve conter "Pet not found"
ERROR Hooks - DIAGNOSTICO DA FALHA:
Ultima requisicao : GET /pet/4089427783579307093
Ultima resposta   : HTTP 500 em 745 ms | Content-Type: application/json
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

- **Behaviors**: cenários organizados por feature (Pet, Store, User), com severidade.
- **Passos** do Gherkin, com request e response anexados em cada chamada HTTP.
- **Anexos** "Log do cenario" (todos) e "Diagnostico da falha" (quando falha).
- **Environment**: ambiente, URL base, timeout, tags, versão do Java e SO da execução.
- **Categories**: falhas classificadas por tipo (API indisponível, 5xx, status inesperado, contrato, SLA, dados).

O Cucumber também gera `target/cucumber-report/cucumber.html` e `cucumber.json`.

## CI

O workflow [`ci.yml`](../.github/workflows/ci.yml) roda este módulo a cada `push`/`pull_request` na `main`,
em paralelo com o `api-java`, usando um Petstore próprio em container. Os relatórios Allure e Surefire ficam
disponíveis como artefatos da execução, e os relatórios da última execução na `main` (Allure e HTML do Cucumber)
ficam publicados em https://lucasqualityassurance.github.io/qa-api-automation-framework/.

## Anatomia de um cenário

Trecho real do `pet.feature`, com anotações (as setas `←` não fazem parte do arquivo):

```gherkin
# language: pt                       ← obrigatório: habilita as palavras-chave em português
@pet                                 ← tag da feature: vale para todos os cenários do arquivo
Funcionalidade: Pet - consulta, atualizacao e remocao

  @smoke @severity=blocker           ← filtro de execução e severidade no Allure
  Cenario: Consultar pet por ID validando contrato e todos os campos
    Dado que existe um pet cadastrado com status "pending"      ← prepara a massa (e registra para limpeza)
    Quando consulto o pet pelo ID                               ← executa a ação e guarda a resposta
    Entao o status da resposta deve ser 200                     ← valida (passo comum, CommonSteps)
    E a resposta deve estar no formato JSON
    E a resposta deve respeitar o contrato "pet-schema.json"    ← valida o JSON Schema
    E os dados do pet retornado devem ser iguais aos cadastrados
```

Os passos genéricos (status, formato, contrato, mensagem) ficam em `CommonSteps` e servem para qualquer recurso.
Os passos específicos ficam em `PetSteps`, `StoreSteps` e `UserSteps`.

## Como adicionar um novo cenário

1. Se a rota for nova, adicione-a em `constants/Endpoints` e crie o método no client do recurso.
2. Crie (ou reutilize) a massa em `factory/`, sempre com `IdGenerator.novoId()`.
3. Escreva o cenário na feature do recurso, reaproveitando os passos existentes, com as tags
   `@smoke` ou `@regressao` e `@severity=...`.
4. Implemente apenas os passos novos (o `dry-run` lista os que faltam):
   - `Dado`: crie a massa, registre-a para limpeza (`ctx.registrarPet` / `registrarPedido` / `registrarUsuario`)
     e use `ctx.exigirSucesso(...)`;
   - `Quando`: execute a ação e guarde a resposta com `ctx.registrarResposta("METODO /rota", response)`;
   - `Entao`: valide a resposta do contexto com `SoftAssertions` e registre no log os valores relevantes.
5. Rode só a feature alterada (`mvn clean test -Dcucumber.features=classpath:features/pet.feature`)
   e confira o log do cenário em `target/logs/cenarios/` e o Allure.

> Dica: ao rodar o `dry-run` com um passo novo, o Cucumber imprime o esqueleto do método (snippet em camelCase)
> pronto para colar na classe de steps.

## Solução de problemas

| Sintoma | Causa | Solução |
|---|---|---|
| `API indisponivel em http://localhost:8080` e `Cenarios: 0` | o Petstore não está ligado | ligue o Petstore (ver [Pré-requisitos](#pré-requisitos)) |
| `API DEGRADADA` no início do log | a API está no ar, mas respondendo 5xx | reinicie o Petstore; na instância pública, use `dev` |
| `Undefined step` / passo sem implementação | o texto do passo na feature não bate com nenhum step | rode o `dry-run` e implemente o snippet sugerido |
| Palavras-chave (`Dado`, `Quando`) não reconhecidas | falta `# language: pt` na primeira linha da feature | adicione a linha |
| Cenários `@inventario` com quantidades erradas | outra execução usando o mesmo Petstore ao mesmo tempo | rode uma execução por vez no ambiente `dev` |
| Porta 8080 ocupada ao ligar o Petstore | já existe um servidor rodando | encerre o processo da porta 8080 ([como fazer](../README.md#6-desligar-o-petstore)) |
| `release version 21 not supported` | o Maven está usando outro Java | ajuste o `JAVA_HOME` para o JDK 21 |
| Relatório Allure vazio | `index.html` aberto direto pelo explorador | use `mvn allure:serve` |

Mais casos no [README principal](../README.md#solução-de-problemas).
