package br.com.petstore.clients;

import br.com.petstore.constants.Endpoints;
import br.com.petstore.constants.Headers;
import br.com.petstore.models.request.Order;
import io.qameta.allure.Step;
import io.restassured.response.Response;

/**
 * Client do recurso /store.
 */
public class StoreClient extends BaseClient {

    @Step("GET /store/inventory - consultar inventario")
    public Response consultarInventario() {
        return noBody()
                .header(Headers.API_KEY, "special-key")
                .get(Endpoints.STORE_INVENTORY);
    }

    @Step("POST /store/order - criar pedido")
    public Response criarPedido(Order order) {
        return json().body(order).post(Endpoints.STORE_ORDER);
    }

    @Step("GET /store/order/{orderId} - buscar pedido {orderId}")
    public Response buscarPedido(Object orderId) {
        return noBody()
                .pathParam(Endpoints.PARAM_ORDER_ID, orderId)
                .get(Endpoints.STORE_ORDER_BY_ID);
    }

    @Step("DELETE /store/order/{orderId} - remover pedido {orderId}")
    public Response removerPedido(Long orderId) {
        return noBody()
                .pathParam(Endpoints.PARAM_ORDER_ID, orderId)
                .delete(Endpoints.STORE_ORDER_BY_ID);
    }
}
