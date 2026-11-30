# api-java-cucumber

Testes da API Swagger Petstore em **BDD** com **REST Assured + Cucumber**, relatório **Allure**.

## Estrutura

```
src/
├── main/java/br/com/petstore/   # mesma base do api-java: config, constants, specs, clients, models
└── test/
    ├── java/br/com/petstore/
    │   ├── factory/    # massa de dados com IDs únicos
    │   ├── context/    # ScenarioContext: compartilha estado entre os steps
    │   ├── steps/      # CommonSteps, PetSteps, StoreSteps, UserSteps
    │   ├── hooks/      # @Before/@After: limpeza da massa e anexos no Allure
    │   └── runners/    # CucumberRunnerTest
    └── resources/
        ├── features/   # pet.feature, store.feature, user.feature
        ├── environments/
        ├── schemas/
        ├── junit-platform.properties
        └── allure.properties
```

## Executar

```bash
mvn clean test                          # ambiente dev (Petstore local na porta 8080)
mvn clean test -Denv=hml                # instância pública
mvn clean test -Dcucumber.filter.tags="@smoke"
mvn allure:serve
```
