# language: pt
@store @inventario
Funcionalidade: Store - consulta e remocao de pedidos
  Como consumidor da API Petstore
  Quero consultar e remover pedidos da loja
  Para garantir que os pedidos e o inventario permanecem consistentes

  # O recurso /store nao possui PUT no contrato da API.
  # A tag @inventario faz os cenarios desta feature rodarem em sequencia entre si
  # (junit-platform.properties): todo pedido criado altera o inventario comparado nas validacoes.

  # ------------------------------------------------------------------
  # GET
  # ------------------------------------------------------------------

  @smoke @severity=blocker
  Cenario: Consultar pedido por ID validando contrato e todos os campos
    Dado que existe um pedido cadastrado com status "approved"
    Quando consulto o pedido pelo ID
    Entao o status da resposta deve ser 200
    E a resposta deve estar no formato JSON
    E a resposta deve respeitar o contrato "order-schema.json"
    E os dados do pedido retornado devem ser iguais aos cadastrados

  @smoke @severity=blocker
  Cenario: Pedido criado soma a sua quantidade no inventario do status
    Dado que a quantidade do inventario no status "approved" foi registrada
    E que existe um pedido cadastrado com status "approved"
    Quando consulto o inventario
    Entao o status da resposta deve ser 200
    E a resposta deve respeitar o contrato "inventory-schema.json"
    E a quantidade do inventario no status "approved" deve aumentar na quantidade do pedido

  @regressao @severity=normal
  Cenario: Consultar pedido com ID inexistente retorna 404
    Quando consulto um pedido com ID inexistente
    Entao o status da resposta deve ser 404
    E o corpo da resposta deve conter "Order not found"

  @regressao @severity=normal
  Cenario: Consultar pedido com ID nao numerico retorna 400
    Quando consulto o pedido pelo ID "abc"
    Entao o status da resposta deve ser 400
    E o corpo da resposta deve conter "Input error"
    E o corpo da resposta deve conter "abc"

  # ------------------------------------------------------------------
  # DELETE
  # ------------------------------------------------------------------

  @smoke @severity=critical
  Cenario: Remover pedido e retirar a sua quantidade do inventario
    Dado que existe um pedido cadastrado com status "placed"
    E que a quantidade do inventario no status "placed" foi registrada
    Quando removo o pedido
    Entao o status da resposta deve ser 200
    E o pedido nao deve mais existir na base
    E a quantidade do inventario no status "placed" deve diminuir na quantidade do pedido

  @regressao @severity=normal
  Cenario: Remover o mesmo pedido novamente e idempotente
    Dado que existe um pedido cadastrado com status "placed"
    E o pedido foi removido
    Quando removo o pedido
    Entao o status da resposta deve ser 200
