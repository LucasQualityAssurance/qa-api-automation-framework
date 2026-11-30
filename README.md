# QA API Automation Framework

[![CI](https://github.com/LucasQualityAssurance/qa-api-automation-framework/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasQualityAssurance/qa-api-automation-framework/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![REST Assured](https://img.shields.io/badge/REST%20Assured-5.5-green)
![JUnit](https://img.shields.io/badge/JUnit-5-blue)
![Cucumber](https://img.shields.io/badge/Cucumber-7-brightgreen)
![Allure](https://img.shields.io/badge/Report-Allure-yellow)

Framework de automação de testes de API para o [Swagger Petstore (OpenAPI 3)](https://github.com/swagger-api/swagger-petstore),
com duas abordagens sobre a mesma API: testes em código com **JUnit 5** e cenários em **BDD com Cucumber**.

## Projetos

| Projeto | Stack | Descrição |
|---|---|---|
| [`api-java`](api-java) | REST Assured + JUnit 5 + Allure | Testes positivos, negativos, de borda e de contrato (JSON Schema) |
| [`api-java-cucumber`](api-java-cucumber) | REST Assured + Cucumber + Allure | Os mesmos fluxos descritos em Gherkin |

## Estrutura

```
qa-api-automation-framework/
├── .github/workflows/ci.yml   # pipeline com matrix: roda os dois projetos em paralelo
├── api-java/                  # REST Assured + JUnit 5
├── api-java-cucumber/         # REST Assured + Cucumber (BDD)
├── .gitignore
├── LICENSE
└── README.md
```

## API alvo

| Recurso | Endpoints |
|---|---|
| **Pet** | `POST /pet`, `PUT /pet`, `GET /pet/{petId}`, `POST /pet/{petId}`, `DELETE /pet/{petId}`, `GET /pet/findByStatus`, `GET /pet/findByTags`, `POST /pet/{petId}/uploadImage` |
| **Store** | `GET /store/inventory`, `POST /store/order`, `GET /store/order/{orderId}`, `DELETE /store/order/{orderId}` |
| **User** | `POST /user`, `POST /user/createWithList`, `GET /user/login`, `GET /user/logout`, `GET /user/{username}`, `PUT /user/{username}`, `DELETE /user/{username}` |

Base path: `/api/v3`

## Ambientes

| `-Denv` | URL | Uso |
|---|---|---|
| `dev` (padrão) | `http://localhost:8080/api/v3` | Petstore em container — usado no CI |
| `hml` / `prod` | `https://petstore3.swagger.io/api/v3` | Instância pública (estado compartilhado, instável) |

A instância pública é compartilhada por qualquer pessoa na internet e retorna `500` com frequência,
por isso o CI sobe um Petstore próprio para cada job, garantindo massa limpa e resultados determinísticos.

## Como rodar

Pré-requisitos: Java 21, Maven 3.9+ e Docker (para o ambiente `dev`).

```bash
# 1. Subir o Petstore local
docker run -d --name petstore -p 8080:8080 swaggerapi/petstore3:unstable

# 2. Rodar os testes de um projeto
cd api-java            # ou api-java-cucumber
mvn clean test         # ambiente dev
mvn clean test -Denv=hml

# 3. Abrir o relatório Allure
mvn allure:serve
```

## CI

O workflow [`ci.yml`](.github/workflows/ci.yml) roda em `push`/`pull_request` na `main` e manualmente (`workflow_dispatch`, com escolha de ambiente).
Cada projeto roda em um job da matrix, com o Petstore como *service container*. Os relatórios Allure e Surefire ficam disponíveis como artefatos da execução.

## Licença

[MIT](LICENSE)
