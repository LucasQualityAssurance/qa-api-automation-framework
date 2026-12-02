package br.com.petstore.specs;

import br.com.petstore.config.ConfigManager;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;

import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.lessThan;

/**
 * Especificacoes de response reutilizaveis (status + SLA de tempo de resposta).
 */
public final class ResponseSpecs {

    private ResponseSpecs() {
    }

    public static ResponseSpecification okJson() {
        return base(200).expectContentType(ContentType.JSON).build();
    }

    public static ResponseSpecification ok() {
        return base(200).build();
    }

    public static ResponseSpecification badRequest() {
        return base(400).build();
    }

    public static ResponseSpecification notFound() {
        return base(404).build();
    }

    // Status arbitrario (usado pelos steps genericos do BDD), sempre com o SLA de tempo
    public static ResponseSpecification status(int status) {
        return base(status).build();
    }

    private static ResponseSpecBuilder base(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectResponseTime(lessThan((long) ConfigManager.timeoutMs()), TimeUnit.MILLISECONDS);
    }
}
