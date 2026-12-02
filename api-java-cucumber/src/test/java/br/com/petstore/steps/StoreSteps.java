package br.com.petstore.steps;

import br.com.petstore.clients.StoreClient;
import br.com.petstore.constants.Messages;
import br.com.petstore.context.ScenarioContext;
import br.com.petstore.factory.IdGenerator;
import br.com.petstore.factory.OrderFactory;
import br.com.petstore.factory.PetFactory;
import br.com.petstore.models.enums.OrderStatus;
import br.com.petstore.models.request.Order;
import br.com.petstore.models.request.Pet;
import br.com.petstore.specs.ResponseSpecs;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps do recurso /store.
 * <p>
 * O inventario (GET /store/inventory) soma a quantidade dos pedidos agrupada por status,
 * por isso e usado para validar o efeito colateral de criacao e remocao de pedidos.
 */
public class StoreSteps {

    private static final Logger LOG = LoggerFactory.getLogger(StoreSteps.class);
    private static final String SCHEMA_INVENTARIO = "schemas/inventory-schema.json";

    private final ScenarioContext ctx;
    private final StoreClient storeClient;

    public StoreSteps(ScenarioContext ctx) {
        this.ctx = ctx;
        this.storeClient = ctx.storeClient();
    }

    // ==================================================================
    // Dado
    // ==================================================================

    @Dado("que existe um pedido cadastrado com status {string}")
    public void queExisteUmPedidoCadastradoComStatus(String status) {
        Pet pet = PetFactory.petValido();
        ctx.registrarPet(pet.id());
        ctx.exigirSucesso("cadastrar pet " + pet.id() + " para o pedido", ctx.petClient().cadastrar(pet));

        Order pedido = OrderFactory.pedidoComStatus(pet.id(), OrderStatus.from(status));
        ctx.registrarPedido(pedido.id());
        ctx.exigirSucesso("criar pedido " + pedido.id(), storeClient.criarPedido(pedido));
        ctx.setPedido(pedido);
        LOG.info("Pedido criado: id={} petId={} quantity={} status={} shipDate={}", pedido.id(), pedido.petId(),
                pedido.quantity(), pedido.status(), pedido.shipDate());
    }

    @Dado("que a quantidade do inventario no status {string} foi registrada")
    public void queAQuantidadeDoInventarioNoStatusFoiRegistrada(String status) {
        int quantidade = quantidadeNoInventario(status);
        ctx.setInventarioAntes(quantidade);
        LOG.info("Inventario '{}' registrado antes da acao: {}", status, quantidade);
    }

    @Dado("o pedido foi removido")
    public void oPedidoFoiRemovido() {
        long id = ctx.pedido().id();
        ctx.exigirSucesso("remover pedido " + id, storeClient.removerPedido(id));
    }

    // ==================================================================
    // Quando
    // ==================================================================

    @Quando("consulto o pedido pelo ID")
    public void consultoOPedidoPeloId() {
        long id = ctx.pedido().id();
        ctx.registrarResposta("GET /store/order/" + id, storeClient.buscarPedido(id));
    }

    @Quando("consulto o pedido pelo ID {string}")
    public void consultoOPedidoPeloIdInformado(String id) {
        ctx.registrarResposta("GET /store/order/" + id, storeClient.buscarPedido(id));
    }

    @Quando("consulto um pedido com ID inexistente")
    public void consultoUmPedidoComIdInexistente() {
        long id = IdGenerator.idInexistente();
        LOG.info("ID inexistente gerado: {}", id);
        ctx.registrarResposta("GET /store/order/" + id, storeClient.buscarPedido(id));
    }

    @Quando("consulto o inventario")
    public void consultoOInventario() {
        ctx.registrarResposta("GET /store/inventory", storeClient.consultarInventario());
    }

    @Quando("removo o pedido")
    public void removoOPedido() {
        long id = ctx.pedido().id();
        ctx.registrarResposta("DELETE /store/order/" + id, storeClient.removerPedido(id));
    }

    // ==================================================================
    // Entao
    // ==================================================================

    @Entao("os dados do pedido retornado devem ser iguais aos cadastrados")
    public void osDadosDoPedidoRetornadoDevemSerIguaisAosCadastrados() {
        Order esperado = ctx.pedido();
        Order consultado = ctx.resposta().as(Order.class);
        LOG.info("Comparando pedido retornado com o cadastrado: {}", consultado);
        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(consultado.id()).as("id").isEqualTo(esperado.id());
            soft.assertThat(consultado.petId()).as("petId").isEqualTo(esperado.petId());
            soft.assertThat(consultado.quantity()).as("quantity").isEqualTo(esperado.quantity());
            soft.assertThat(consultado.status()).as("status").isEqualTo(esperado.status());
            soft.assertThat(consultado.complete()).as("complete").isEqualTo(esperado.complete());
            soft.assertThat(consultado.shipDate()).as("shipDate")
                    .isNotBlank()
                    .startsWith(esperado.shipDate().substring(0, 19));
        });
    }

    @Entao("a quantidade do inventario no status {string} deve aumentar na quantidade do pedido")
    public void aQuantidadeDoInventarioDeveAumentar(String status) {
        validarInventario(status, ctx.inventarioAntes() + ctx.pedido().quantity());
    }

    @Entao("a quantidade do inventario no status {string} deve diminuir na quantidade do pedido")
    public void aQuantidadeDoInventarioDeveDiminuir(String status) {
        validarInventario(status, ctx.inventarioAntes() - ctx.pedido().quantity());
    }

    @Entao("o pedido nao deve mais existir na base")
    public void oPedidoNaoDeveMaisExistirNaBase() {
        long id = ctx.pedido().id();
        Response resposta = storeClient.buscarPedido(id);
        ctx.validar("GET /store/order/" + id + " (esperado inexistente)", resposta, ResponseSpecs.notFound(), 404);
        assertThat(resposta.asString()).contains(Messages.ORDER_NOT_FOUND);
        LOG.info("Pedido {} nao existe na base (404)", id);
    }

    // ==================================================================
    // Apoio
    // ==================================================================

    private void validarInventario(String status, int esperado) {
        int atual = quantidadeNoInventario(status);
        LOG.info("Inventario '{}': antes={} atual={} esperado={} (quantidade do pedido={})",
                status, ctx.inventarioAntes(), atual, esperado, ctx.pedido().quantity());
        assertThat(atual).as("quantidade no inventario '" + status + "'").isEqualTo(esperado);
    }

    private int quantidadeNoInventario(String status) {
        Response resposta = storeClient.consultarInventario();
        ctx.validar("GET /store/inventory", resposta, ResponseSpecs.okJson(), 200);
        resposta.then().body(matchesJsonSchemaInClasspath(SCHEMA_INVENTARIO));
        Map<String, Integer> inventario = resposta.as(new TypeRef<>() {
        });
        return inventario.getOrDefault(OrderStatus.from(status).value(), 0);
    }
}
