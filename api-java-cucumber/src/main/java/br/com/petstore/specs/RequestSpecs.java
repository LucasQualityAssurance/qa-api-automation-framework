package br.com.petstore.specs;

import br.com.petstore.config.ConfigManager;
import br.com.petstore.filters.RestLoggingFilter;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Especificacoes de request reutilizaveis.
 * Toda chamada passa pelo filtro de log e pelo anexo automatico do Allure.
 */
public final class RequestSpecs {

    private RequestSpecs() {
    }

    // Spec padrao: JSON na ida e na volta
    public static RequestSpecification json() {
        return baseBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }

    // Spec sem Content-Type, para chamadas com query params / sem corpo
    public static RequestSpecification noBody() {
        return baseBuilder()
                .setAccept(ContentType.JSON)
                .build();
    }

    private static RequestSpecBuilder baseBuilder() {
        return new RequestSpecBuilder()
                .setBaseUri(ConfigManager.baseUrl())
                .setBasePath(ConfigManager.basePath())
                .setConfig(httpConfig())
                .addFilter(new RestLoggingFilter())
                .addFilter(new AllureRestAssured());
    }

    private static RestAssuredConfig httpConfig() {
        int timeout = ConfigManager.timeoutMs();
        return RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                .setParam("http.connection.timeout", timeout)
                .setParam("http.socket.timeout", timeout));
    }
}
