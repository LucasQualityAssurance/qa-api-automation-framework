# QA API Automation Framework

[![CI](https://github.com/LucasQualityAssurance/qa-api-automation-framework/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasQualityAssurance/qa-api-automation-framework/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![REST Assured](https://img.shields.io/badge/REST%20Assured-5.5-green)
![JUnit](https://img.shields.io/badge/JUnit-5-blue)
![Cucumber](https://img.shields.io/badge/Cucumber-7-brightgreen)
![Allure](https://img.shields.io/badge/Report-Allure-yellow)

Framework de automação de testes de API para o [Swagger Petstore (OpenAPI 3)](https://github.com/swagger-api/swagger-petstore),
com duas abordagens sobre a mesma API: testes em código com **JUnit 5** e cenários em **BDD com Cucumber**.

## 📊 Resultados do CI

**[➡️ Ver o resultado da última execução do CI (api-java e api-java-cucumber)](https://lucasqualityassurance.github.io/qa-api-automation-framework/)**

| Projeto | Último resultado | Relatório |
|---|---|---|
| `api-java` | [![api-java](https://img.shields.io/endpoint?url=https%3A%2F%2Flucasqualityassurance.github.io%2Fqa-api-automation-framework%2Fapi-java%2Fbadge.json)](https://lucasqualityassurance.github.io/qa-api-automation-framework/api-java/) | [Allure](https://lucasqualityassurance.github.io/qa-api-automation-framework/api-java/) |
| `api-java-cucumber` | [![api-java-cucumber](https://img.shields.io/endpoint?url=https%3A%2F%2Flucasqualityassurance.github.io%2Fqa-api-automation-framework%2Fapi-java-cucumber%2Fbadge.json)](https://lucasqualityassurance.github.io/qa-api-automation-framework/api-java-cucumber/) | [Allure](https://lucasqualityassurance.github.io/qa-api-automation-framework/api-java-cucumber/) |

A página é atualizada automaticamente a cada execução do CI na `main`: os dois projetos rodam ao mesmo tempo
e, ao final, o painel mostra total, aprovados, falhas e duração de cada um, com link para o relatório Allure completo.

Este README é o guia geral: explica o que é cada projeto, como preparar a máquina, ligar a API,
rodar os testes, ler os resultados e resolver os problemas mais comuns. Os detalhes de cada projeto
(arquitetura, cobertura, logs e como criar novos testes) estão no README do próprio projeto.

## Sumário

- [Resultados do CI](#-resultados-do-ci)
- [Projetos](#projetos)
- [Estrutura do repositório](#estrutura-do-repositório)
- [API alvo](#api-alvo)
- [Ambientes](#ambientes)
- [Guia rápido](#guia-rápido)
- [Passo a passo completo](#passo-a-passo-completo)
- [Rodando pelo IntelliJ IDEA](#rodando-pelo-intellij-idea)
- [Entendendo o resultado](#entendendo-o-resultado)
- [Solução de problemas](#solução-de-problemas)
- [CI](#ci)
- [Licença](#licença)

## Projetos

| Projeto | Stack | Descrição | Status |
|---|---|---|---|
| [`api-java`](api-java) | REST Assured + JUnit 5 + Allure | 13 testes positivos, negativos, de borda e de contrato (JSON Schema) | ✅ Pronto |
| [`api-java-cucumber`](api-java-cucumber) | REST Assured + Cucumber + Allure | 26 cenários em Gherkin (português) cobrindo os mesmos fluxos, com log por cenário | ✅ Pronto |

Os dois projetos compartilham a mesma arquitetura (clients, specs, models, factories e schemas) e focam
em cenários detalhados de **GET, PUT e DELETE**. A diferença está na forma de escrever os testes:

| | `api-java` | `api-java-cucumber` |
|---|---|---|
| Onde o teste é escrito | classes Java (`PetTest`, `StoreTest`, `UserTest`) | arquivos `.feature` em português (`Dado` / `Quando` / `Entao`) |
| Unidade de execução | teste JUnit dividido em etapas | cenário Cucumber dividido em passos |
| Filtro por tag | `-Dgroups=smoke` | `-Dcucumber.filter.tags="@smoke"` |
| Paralelismo | por classe de teste | por cenário (4 em paralelo) |
| Indicado para | quem lê e mantém código | quem precisa ler o teste como especificação de negócio |

## Estrutura do repositório

```
qa-api-automation-framework/
├── .github/
│   ├── workflows/
│   │   ├── ci.yml             # pipeline principal: roda os dois projetos em paralelo e publica os resultados
│   │   └── api-java.yml       # pipeline reutilizável do api-java (stand-by: manual ou workflow_call)
│   └── scripts/
│       └── build-ci-site.sh   # monta o painel de resultados publicado no GitHub Pages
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

O ambiente é escolhido com `-Denv=<nome>`. Cada um tem um arquivo em `src/test/resources/environments/`.

| `-Denv` | URL | Timeout (SLA) | Uso |
|---|---|---|---|
| `dev` (padrão) | `http://localhost:8080/api/v3` | 10 s | Petstore na sua máquina (Maven ou Docker). No CI, em container |
| `hml` / `prod` | `https://petstore3.swagger.io/api/v3` | 20 s | Instância pública (estado compartilhado, instável) |

A instância pública é compartilhada por qualquer pessoa na internet e retorna `500` com frequência,
principalmente em escritas de pet e user. Por isso o padrão é o `dev`: um Petstore só seu, com massa
limpa e resultados determinísticos.

Qualquer valor do arquivo de ambiente pode ser sobrescrito na linha de comando, por exemplo
`-Dbase.url=http://outro-host:9090` ou `-Dtimeout.ms=30000`.

## Guia rápido

Para quem já tem Java 21 e Maven instalados:

```bash
# Terminal 1 - liga a API (deixe aberto)
git clone https://github.com/swagger-api/swagger-petstore.git
cd swagger-petstore
mvn package jetty:run

# Terminal 2 - roda os testes
git clone https://github.com/LucasQualityAssurance/qa-api-automation-framework.git
cd qa-api-automation-framework/api-java-cucumber   # ou api-java
mvn clean test
mvn allure:serve
```

## Passo a passo completo

### 1. Instalar e conferir os pré-requisitos

| Ferramenta | Versão | Como conferir | Observação |
|---|---|---|---|
| Java (JDK) | 21 | `java -version` | precisa ser JDK, não apenas JRE |
| Maven | 3.9+ | `mvn -version` | a saída deve mostrar `Java version: 21` |
| Git | qualquer | `git --version` | |
| Docker | qualquer | `docker --version` | **opcional**, só para a opção 2 do passo 3 |

> Se `mvn -version` mostrar outra versão do Java, ajuste a variável de ambiente `JAVA_HOME`
> para a pasta do JDK 21 e abra um novo terminal.

### 2. Clonar este repositório

```bash
git clone https://github.com/LucasQualityAssurance/qa-api-automation-framework.git
cd qa-api-automation-framework
```

### 3. Ligar o Petstore (ambiente `dev`)

Os testes não sobem a API sozinhos: ela precisa estar no ar **antes** de rodar os testes.
Escolha uma das opções.

**Opção 1 - sem Docker (Java + Maven).** Em um terminal **separado**, que deve ficar aberto enquanto
você testa:

```bash
git clone https://github.com/swagger-api/swagger-petstore.git
cd swagger-petstore
mvn package jetty:run
```

- A primeira execução demora alguns minutos, porque o Maven baixa as dependências.
- O servidor está pronto quando aparecer `Started Server` no log.
- Clone o `swagger-petstore` uma vez só. Nas próximas vezes, basta entrar na pasta e rodar `mvn package jetty:run`.

**Opção 2 - com Docker:**

```bash
docker run -d --name petstore -p 8080:8080 swaggerapi/petstore3:unstable
```

Nas próximas vezes, use `docker start petstore`.

**Conferir se a API está no ar** (vale para as duas opções): abra http://localhost:8080/api/v3/pet/1
no navegador ou rode:

```bash
curl http://localhost:8080/api/v3/pet/1
```

A resposta deve ser um JSON com os dados de um pet.

### 4. Rodar os testes

Em outro terminal, entre na pasta do projeto que quer executar:

```bash
cd api-java            # ou: cd api-java-cucumber
mvn clean test         # roda tudo no ambiente dev
```

Variações úteis:

```bash
# api-java
mvn clean test -Dgroups=smoke                             # só os testes smoke
mvn clean test -Dtest=PetTest                             # só uma classe

# api-java-cucumber
mvn clean test -Dcucumber.filter.tags="@smoke"            # só os cenários smoke
mvn clean test -Dcucumber.filter.tags="@pet and @smoke"   # combinação de tags
mvn clean test -Dcucumber.features=classpath:features/user.feature   # só uma feature

# nos dois projetos
mvn clean test -Denv=hml                                  # instância pública (sem precisar ligar o Petstore)
mvn clean test -Dlog.level=DEBUG                          # log com headers e stack trace
```

### 5. Ver o relatório Allure

```bash
mvn allure:serve
```

O comando gera o relatório e abre no navegador. Para só gerar o HTML (em `target/site/allure-maven-plugin`),
use `mvn allure:report`.

> Não abra o `index.html` do relatório direto pelo explorador de arquivos: ele precisa ser servido por HTTP
> e aparece vazio. Use sempre `mvn allure:serve`.

### 6. Desligar o Petstore

| Como foi ligado | Como desligar |
|---|---|
| Maven (`jetty:run`) | `Ctrl+C` no terminal do servidor |
| Maven, mas o terminal foi fechado | ver abaixo |
| Docker | `docker stop petstore` (ou `docker rm -f petstore` para remover o container) |

Se o terminal do servidor foi fechado e a porta 8080 continua ocupada, encerre o processo que está nela:

```powershell
# Windows - PowerShell
Get-NetTCPConnection -LocalPort 8080 -State Listen | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }
```

```cmd
:: Windows - cmd
netstat -ano | findstr :8080
taskkill /PID <numero_do_PID> /F
```

```bash
# Linux / macOS
kill $(lsof -t -i:8080)
```

## Rodando pelo IntelliJ IDEA

1. Abra a pasta do projeto (`api-java` ou `api-java-cucumber`) com **File > Open**. O IntelliJ reconhece o `pom.xml`
   e importa as dependências.
2. Confira em **File > Project Structure > Project** se o SDK é o **Java 21**.
3. Ligue o Petstore pelo **Terminal** do próprio IntelliJ (uma aba só para ele), como no [passo 3](#3-ligar-o-petstore-ambiente-dev).
4. Rode os testes de uma destas formas:
   - aba **Maven** (lateral direita) > **Lifecycle** > duplo clique em `test`;
   - clique com o botão direito na classe de teste (`PetTest`, por exemplo) ou no runner `CucumberRunnerTest` > **Run**.
5. Para passar parâmetros (como `-Denv=hml`), edite a configuração de execução em **Run > Edit Configurations**.

> Para o projeto Cucumber, instale o plugin **Cucumber for Java** (e o **Gherkin**) para ter destaque de sintaxe
> e navegação do passo da feature até o código.

## Entendendo o resultado

| Onde olhar | O que tem |
|---|---|
| Console | andamento em tempo real e o resumo no final (`Tests run`, `Failures`, `Errors`) |
| `target/logs/execucao.log` | log completo da execução, com cada request e response |
| `target/logs/cenarios/` | (só no Cucumber) um arquivo de log por cenário, com o status no nome |
| `target/surefire-reports/` | resultado no formato JUnit (usado pelo CI e pelas IDEs) |
| Relatório Allure | etapas, request/response anexados, ambiente e falhas agrupadas por categoria |

As falhas são classificadas no Allure em categorias, para separar problema de ambiente de problema real:

| Categoria | Significado provável |
|---|---|
| API indisponível | o Petstore não está no ar ou a URL está errada |
| Erro no servidor (5xx) | a API quebrou; comum na instância pública |
| Status HTTP inesperado | a API respondeu, mas com um status diferente do esperado |
| Quebra de contrato (JSON Schema) | a resposta não segue o formato definido no contrato |
| SLA de tempo de resposta | a resposta demorou mais que o `timeout.ms` do ambiente |
| Divergência de dados | um campo voltou com valor diferente do enviado |
| Erro de automação | erro no próprio código de teste |

## Solução de problemas

| Sintoma | Causa | Solução |
|---|---|---|
| `API indisponivel em http://localhost:8080` e `Cenarios: 0` | o Petstore não está ligado | faça o [passo 3](#3-ligar-o-petstore-ambiente-dev) e confira em http://localhost:8080/api/v3/pet/1 |
| `Connection refused` | mesmo caso acima | idem |
| `API DEGRADADA` no início do log | a API está no ar, mas respondendo 5xx | reinicie o Petstore; na instância pública, tente mais tarde ou use `dev` |
| Muitas falhas com HTTP 500 usando `-Denv=hml` | instabilidade da instância pública | use o ambiente `dev` |
| `Address already in use` / porta 8080 ocupada ao ligar o Petstore | já existe um servidor na porta | desligue o processo antigo (ver [passo 6](#6-desligar-o-petstore)) |
| `release version 21 not supported` / `invalid target release` | o Maven está usando outro Java | ajuste o `JAVA_HOME` para o JDK 21 e confira com `mvn -version` |
| Relatório Allure vazio | `index.html` aberto direto pelo explorador | use `mvn allure:serve` |
| Relatório Allure sem resultados | os testes não rodaram antes | rode `mvn clean test` e depois `mvn allure:serve` |
| Falhas de SLA de tempo | máquina lenta ou rede instável | aumente o limite com `-Dtimeout.ms=30000` |

## CI

| Workflow | Quando roda | O que faz |
|---|---|---|
| [`ci.yml`](.github/workflows/ci.yml) | `push` e `pull_request` na `main`, e manualmente (`workflow_dispatch`, com escolha de ambiente) | Roda os dois projetos em paralelo (matrix), cada um com seu próprio Petstore em *service container*. Publica o painel de resultados no GitHub Pages e os relatórios Allure, logs e Surefire como artefatos |
| [`api-java.yml`](.github/workflows/api-java.yml) | Stand-by: apenas manual ou chamado por outro workflow (`workflow_call`) | Roda o `api-java` com escolha de ambiente e tag (`smoke`, `regressao`), gera um resumo na página da execução e publica relatório, resultados, logs e Surefire |

Fluxo do `ci.yml`:

```
push na main
   │
   ├──► job api-java           (Petstore próprio) ──► testes ──► relatório Allure ─┐
   │                                                                               ├──► job "Publicar resultados"
   └──► job api-java-cucumber  (Petstore próprio) ──► testes ──► relatório Allure ─┘        │
                                                                                            ▼
                                                     GitHub Pages: painel + relatório Allure de cada projeto
```

- Os dois projetos rodam **ao mesmo tempo**, em jobs independentes: a falha de um não interrompe o outro.
- O painel é publicado **mesmo quando há falhas**, para que o resultado possa ser analisado.
- Execuções de `pull_request` rodam os testes, mas não alteram o painel publicado.
- O histórico do Allure é mantido entre as execuções, então o gráfico de tendência mostra a evolução dos resultados.
- O resumo de cada projeto (total, aprovados, falhas, duração) também aparece na página da execução, na aba **Actions**.

Para rodar manualmente: aba **Actions** > escolha o workflow > **Run workflow** > selecione o ambiente.

Para baixar os relatórios: abra a execução na aba **Actions** e, no fim da página, baixe os artefatos
(`allure-report-<projeto>`, `surefire-reports-<projeto>`). Descompacte o relatório e abra com
`allure open <pasta>` (servido por HTTP).

## Licença

[MIT](LICENSE)
