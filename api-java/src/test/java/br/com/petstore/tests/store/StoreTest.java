package br.com.petstore.tests.store;

import br.com.petstore.base.BaseTest;
import br.com.petstore.constants.Messages;
import br.com.petstore.factory.IdGenerator;
import br.com.petstore.factory.OrderFactory;
import br.com.petstore.factory.PetFactory;
import br.com.petstore.models.enums.OrderStatus;
import br.com.petstore.models.request.Order;
import br.com.petstore.models.request.Pet;
import br.com.petstore.specs.ResponseSpecs;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * O recurso /store nao possui PUT no contrato da API: cobertura de GET e DELETE.
 * <p>
 * O inventario (GET /store/inventory) soma a quantidade dos pedidos agrupada por status,
 * por isso e usado para validar o efeito colateral de criacao e remocao de pedidos.
 */
@Epic("Petstore API")
@Feature("Store")
@DisplayName("Store - GET e DELETE")
class StoreTest extends BaseTest {

    private static final String SCHEMA_ORDER = "schemas/order-schema.json";
    private static final String SCHEMA_INVENTARIO = "schemas/inventory-schema.json";

    // ==================================================================
    // GET
    // ==================================================================

    @Test
    @Tag("smoke")
    @Story("GET - Consulta de pedido")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("GET - Deve consultar o pedido validando contrato, campos e reflexo no inventario")
    @Description("""
            Valida GET /store/order/{orderId} (contrato e todos os campos) e
            GET /store/inventory (contrato e soma da quantidade do pedido no status correspondente).""")
    void deveConsultarPedido() {
        int inventarioAntes = etapaComRetorno("GET /store/inventory: quantidade inicial em 'approved'",
                () -> quantidadeNoInventario(OrderStatus.APPROVED));

        Order pedido = criarPedido(OrderStatus.APPROVED);

        etapa("GET /store/order/{orderId}: valida contrato e todos os campos", () -> {
            Response resposta = storeClient.buscarPedido(pedido.id())
                    .then().spec(ResponseSpecs.okJson())
                    .body(matchesJsonSchemaInClasspath(SCHEMA_ORDER))
                    .extract().response();

            Order consultado = resposta.as(Order.class);
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(resposta.contentType()).as("Content-Type").contains("application/json");
                soft.assertThat(consultado.id()).as("id").isEqualTo(pedido.id());
                soft.assertThat(consultado.petId()).as("petId").isEqualTo(pedido.petId());
                soft.assertThat(consultado.quantity()).as("quantity").isEqualTo(pedido.quantity());
                soft.assertThat(consultado.status()).as("status").isEqualTo(OrderStatus.APPROVED);
                soft.assertThat(consultado.complete()).as("complete").isEqualTo(pedido.complete());
                soft.assertThat(consultado.shipDate()).as("shipDate")
                        .isNotBlank()
                        .startsWith(pedido.shipDate().substring(0, 19));
            });
        });

        etapa("GET /store/inventory: contrato e soma da quantidade do pedido em 'approved'", () -> {
            Map<String, Integer> inventario = consultarInventario();
            log.info("Inventario 'approved': antes={} depois={} (quantidade do pedido={})",
                    inventarioAntes, inventario.get(OrderStatus.APPROVED.value()), pedido.quantity());

            assertThat(inventario.get(OrderStatus.APPROVED.value()))
                    .isEqualTo(inventarioAntes + pedido.quantity());
        });
    }

    @Test
    @Tag("regressao")
    @Story("GET - Consulta de pedido")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET - Deve rejeitar consultas de pedido invalidas com 404 e 400")
    void deveRejeitarConsultasInvalidas() {
        etapa("GET /store/order/{orderId} inexistente retorna 404", () -> {
            String corpo = storeClient.buscarPedido(IdGenerator.idInexistente())
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.ORDER_NOT_FOUND);
        });

        etapa("GET /store/order/{orderId} com ID nao numerico retorna 400", () -> {
            String corpo = storeClient.buscarPedido("abc")
                    .then().spec(ResponseSpecs.badRequest())
                    .extract().asString();
            assertThat(corpo).contains(Messages.INPUT_ERROR).contains("abc");
        });
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    @Test
    @Tag("smoke")
    @Story("DELETE - Remocao de pedido")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE - Deve remover o pedido, retirar a quantidade do inventario e ser idempotente")
    @Description("""
            Remove o pedido via DELETE /store/order/{orderId} e valida que a consulta passa a retornar 404,
            que a quantidade sai do inventario e que o DELETE repetido continua retornando 200.""")
    void deveRemoverPedido() {
        Order pedido = criarPedido(OrderStatus.PLACED);
        int inventarioAntes = etapaComRetorno("GET /store/inventory: quantidade em 'placed' com o pedido",
                () -> quantidadeNoInventario(OrderStatus.PLACED));

        etapa("DELETE /store/order/{orderId} retorna 200", () ->
                storeClient.removerPedido(pedido.id()).then().spec(ResponseSpecs.ok()));

        etapa("GET /store/order/{orderId} retorna 404 apos a remocao", () -> {
            String corpo = storeClient.buscarPedido(pedido.id())
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.ORDER_NOT_FOUND);
        });

        etapa("GET /store/inventory: quantidade do pedido saiu de 'placed'", () ->
                assertThat(quantidadeNoInventario(OrderStatus.PLACED))
                        .isEqualTo(inventarioAntes - pedido.quantity()));

        etapa("DELETE repetido no mesmo ID e idempotente (200)", () ->
                storeClient.removerPedido(pedido.id()).then().spec(ResponseSpecs.ok()));
    }

    // ==================================================================
    // Apoio
    // ==================================================================

    private Order criarPedido(OrderStatus status) {
        return etapaComRetorno("Pre-condicao: cadastrar pet e criar pedido '" + status + "'", () -> {
            Pet pet = PetFactory.petValido();
            registrarPet(pet.id());
            petClient.cadastrar(pet).then().spec(ResponseSpecs.okJson());

            Order pedido = OrderFactory.pedidoComStatus(pet.id(), status);
            registrarPedido(pedido.id());
            storeClient.criarPedido(pedido).then().spec(ResponseSpecs.okJson());
            return pedido;
        });
    }

    private Map<String, Integer> consultarInventario() {
        return storeClient.consultarInventario()
                .then().spec(ResponseSpecs.okJson())
                .body(matchesJsonSchemaInClasspath(SCHEMA_INVENTARIO))
                .extract().as(new TypeRef<>() {
                });
    }

    private int quantidadeNoInventario(OrderStatus status) {
        return consultarInventario().getOrDefault(status.value(), 0);
    }
}
