# language: pt
@pet
Funcionalidade: Pet - consulta, atualizacao e remocao
  Como consumidor da API Petstore
  Quero consultar, atualizar e remover pets
  Para garantir que o cadastro de pets permanece consistente

  # ------------------------------------------------------------------
  # GET
  # ------------------------------------------------------------------

  @smoke @severity=blocker
  Cenario: Consultar pet por ID validando contrato e todos os campos
    Dado que existe um pet cadastrado com status "pending"
    Quando consulto o pet pelo ID
    Entao o status da resposta deve ser 200
    E a resposta deve estar no formato JSON
    E a resposta deve respeitar o contrato "pet-schema.json"
    E os dados do pet retornado devem ser iguais aos cadastrados

  @smoke @severity=blocker
  Cenario: Consultar pets por status retorna o pet e somente o status filtrado
    Dado que existe um pet cadastrado com status "pending"
    Quando consulto os pets com status "pending"
    Entao o status da resposta deve ser 200
    E a resposta deve respeitar o contrato "pet-list-schema.json"
    E a lista deve conter o pet cadastrado
    E todos os pets da lista devem ter o status "pending"

  @smoke @severity=critical
  Cenario: Consultar pets pela tag exclusiva retorna somente o pet cadastrado
    Dado que existe um pet cadastrado com status "pending"
    Quando consulto os pets pela tag exclusiva do pet
    Entao o status da resposta deve ser 200
    E a lista deve conter somente o pet cadastrado

  @regressao @severity=normal
  Cenario: Consultar pet com ID inexistente retorna 404
    Quando consulto um pet com ID inexistente
    Entao o status da resposta deve ser 404
    E o corpo da resposta deve conter "Pet not found"

  @regressao @severity=normal
  Cenario: Consultar pet com ID nao numerico retorna 400
    Quando consulto o pet pelo ID "abc"
    Entao o status da resposta deve ser 400
    E o corpo da resposta deve conter "Input error"
    E o corpo da resposta deve conter "abc"

  @regressao @severity=normal
  Cenario: Consultar pets com status fora do enum retorna 400
    Quando consulto os pets com status "inexistente"
    Entao o status da resposta deve ser 400
    E o corpo da resposta deve conter "Input error"
    E o corpo da resposta deve conter "available, pending, sold"

  # ------------------------------------------------------------------
  # PUT
  # ------------------------------------------------------------------

  @smoke @severity=critical
  Cenario: Atualizar todos os campos do pet e persistir a alteracao
    Dado que existe um pet cadastrado com status "available"
    Quando atualizo todos os campos do pet para o status "sold"
    Entao o status da resposta deve ser 200
    E a resposta deve respeitar o contrato "pet-schema.json"
    E a resposta do PUT deve refletir os dados enviados
    E a consulta do pet pelo ID deve retornar os dados atualizados
    E o pet nao deve constar na busca por status "available"
    E o pet deve constar na busca por status "sold"

  @regressao @severity=normal
  Cenario: Atualizar pet inexistente retorna 404 sem criar o registro
    Quando atualizo um pet com ID inexistente
    Entao o status da resposta deve ser 404
    E o corpo da resposta deve conter "Pet not found"
    E o pet nao deve mais existir na base

  # ------------------------------------------------------------------
  # DELETE
  # ------------------------------------------------------------------

  @smoke @severity=critical
  Cenario: Remover pet e torna-lo indisponivel em todas as consultas
    Dado que existe um pet cadastrado com status "available"
    Quando removo o pet
    Entao o status da resposta deve ser 200
    E o corpo da resposta deve conter "Pet deleted"
    E o pet nao deve mais existir na base
    E o pet nao deve constar na busca por status "available"
    E a busca pela tag exclusiva do pet deve retornar lista vazia

  @regressao @severity=normal
  Cenario: Atualizar pet removido retorna 404
    Dado que existe um pet cadastrado com status "available"
    E o pet foi removido
    Quando atualizo o nome do pet para "pos-remocao"
    Entao o status da resposta deve ser 404

  @regressao @severity=normal
  Cenario: Remover o mesmo pet novamente e idempotente
    Dado que existe um pet cadastrado com status "available"
    E o pet foi removido
    Quando removo o pet
    Entao o status da resposta deve ser 200
