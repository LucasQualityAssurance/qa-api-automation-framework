package br.com.petstore.clients;

import br.com.petstore.specs.RequestSpecs;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * Classe base dos clients. Cada client representa um recurso da API
 * e expoe apenas chamadas HTTP (sem asserts), retornando o Response bruto.
 */
public abstract class BaseClient {

    protected RequestSpecification json() {
        return given().spec(RequestSpecs.json());
    }

    protected RequestSpecification noBody() {
        return given().spec(RequestSpecs.noBody());
    }
}
