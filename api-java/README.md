# api-java

Testes da API Swagger Petstore com **REST Assured + JUnit 5**, relatório **Allure**.

## Estrutura

```
src/
├── main/java/br/com/petstore/
│   ├── config/        # ConfigManager: lê o ambiente (-Denv) e expõe URL e timeout
│   ├── constants/     # Endpoints: rotas centralizadas
│   ├── specs/         # RequestSpecs / ResponseSpecs reutilizáveis
│   ├── clients/       # BaseClient + PetClient, StoreClient, UserClient
│   └── models/
│       ├── request/   # payloads enviados (Pet, Order, User)
│       └── response/  # respostas de erro/mensagens
└── test/
    ├── java/br/com/petstore/
    │   ├── base/      # BaseTest: setup/teardown e limpeza da massa
    │   ├── factory/   # massa de dados com IDs únicos
    │   └── tests/     # pet, store, user, contract
    └── resources/
        ├── environments/            # dev, hml, prod
        ├── schemas/                 # JSON Schemas para teste de contrato
        ├── junit-platform.properties
        └── allure.properties
```

## Executar

```bash
mvn clean test                 # ambiente dev (Petstore local na porta 8080)
mvn clean test -Denv=hml       # instância pública
mvn allure:serve               # abre o relatório
```
