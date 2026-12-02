# language: pt
@user
Funcionalidade: User - consulta, sessao, atualizacao e remocao
  Como consumidor da API Petstore
  Quero consultar, autenticar, atualizar e remover usuarios
  Para garantir que o cadastro de usuarios permanece consistente

  # ------------------------------------------------------------------
  # GET
  # ------------------------------------------------------------------

  @smoke @severity=blocker
  Cenario: Consultar usuario por username validando contrato e todos os campos
    Dado que existe um usuario cadastrado
    Quando consulto o usuario pelo username
    Entao o status da resposta deve ser 200
    E a resposta deve estar no formato JSON
    E a resposta deve respeitar o contrato "user-schema.json"
    E os dados do usuario retornado devem ser iguais aos cadastrados

  @smoke @severity=blocker
  Cenario: Login retorna a sessao e os headers de controle
    Dado que existe um usuario cadastrado
    Quando faco login com as credenciais do usuario
    Entao o status da resposta deve ser 200
    E o corpo da resposta deve conter "Logged in user session:"
    E o header "X-Rate-Limit" deve conter somente digitos
    E o header "X-Expires-After" deve estar preenchido

  @smoke @severity=critical
  Cenario: Logout encerra a sessao
    Dado que existe um usuario cadastrado
    E o usuario esta logado
    Quando faco logout
    Entao o status da resposta deve ser 200
    E o corpo da resposta deve conter "User logged out"

  @regressao @severity=normal
  Cenario: Consultar usuario inexistente retorna 404
    Quando consulto um usuario inexistente
    Entao o status da resposta deve ser 404
    E o corpo da resposta deve conter "User not found"

  # ------------------------------------------------------------------
  # PUT
  # ------------------------------------------------------------------

  @smoke @severity=critical
  Cenario: Atualizar todos os campos editaveis do usuario e persistir a alteracao
    Dado que existe um usuario cadastrado
    Quando atualizo todos os campos editaveis do usuario
    Entao o status da resposta deve ser 200
    E a consulta do usuario deve retornar os dados atualizados

  @regressao @severity=normal
  Cenario: Atualizar usuario inexistente retorna 404 sem criar o registro
    Quando atualizo um usuario inexistente
    Entao o status da resposta deve ser 404
    E o corpo da resposta deve conter "User not found"
    E o usuario nao deve mais existir na base

  # ------------------------------------------------------------------
  # DELETE
  # ------------------------------------------------------------------

  @smoke @severity=critical
  Cenario: Remover usuario e impedir consultas posteriores
    Dado que existe um usuario cadastrado
    Quando removo o usuario
    Entao o status da resposta deve ser 200
    E o usuario nao deve mais existir na base

  @regressao @severity=normal
  Cenario: Atualizar usuario removido retorna 404
    Dado que existe um usuario cadastrado
    E o usuario foi removido
    Quando atualizo todos os campos editaveis do usuario
    Entao o status da resposta deve ser 404

  @regressao @severity=normal
  Cenario: Remover o mesmo usuario novamente e idempotente
    Dado que existe um usuario cadastrado
    E o usuario foi removido
    Quando removo o usuario
    Entao o status da resposta deve ser 200
