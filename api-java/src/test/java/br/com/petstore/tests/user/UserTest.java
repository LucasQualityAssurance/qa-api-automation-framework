package br.com.petstore.tests.user;

import br.com.petstore.base.BaseTest;
import br.com.petstore.constants.Headers;
import br.com.petstore.constants.Messages;
import br.com.petstore.factory.UserFactory;
import br.com.petstore.models.request.User;
import br.com.petstore.specs.ResponseSpecs;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

@Epic("Petstore API")
@Feature("User")
@DisplayName("User - GET, PUT e DELETE")
class UserTest extends BaseTest {

    private static final String SCHEMA_USER = "schemas/user-schema.json";

    // ==================================================================
    // GET
    // ==================================================================

    @Test
    @Tag("smoke")
    @Story("GET - Consulta de usuario")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("GET - Deve consultar o usuario validando contrato, campos e sessao (login/logout)")
    @Description("""
            Valida GET /user/{username} (contrato e todos os campos),
            GET /user/login (mensagem e headers X-Rate-Limit / X-Expires-After) e GET /user/logout.""")
    void deveConsultarUsuario() {
        User usuario = criarUsuario();

        etapa("GET /user/{username}: valida contrato e todos os campos", () -> {
            Response resposta = userClient.buscarPorUsername(usuario.username())
                    .then().spec(ResponseSpecs.okJson())
                    .body(matchesJsonSchemaInClasspath(SCHEMA_USER))
                    .extract().response();

            User consultado = resposta.as(User.class);
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(resposta.contentType()).as("Content-Type").contains("application/json");
                soft.assertThat(consultado.id()).as("id").isEqualTo(usuario.id());
                soft.assertThat(consultado.username()).as("username").isEqualTo(usuario.username());
                soft.assertThat(consultado.firstName()).as("firstName").isEqualTo(usuario.firstName());
                soft.assertThat(consultado.lastName()).as("lastName").isEqualTo(usuario.lastName());
                soft.assertThat(consultado.email()).as("email").isEqualTo(usuario.email());
                soft.assertThat(consultado.password()).as("password").isEqualTo(usuario.password());
                soft.assertThat(consultado.phone()).as("phone").isEqualTo(usuario.phone());
                soft.assertThat(consultado.userStatus()).as("userStatus").isEqualTo(usuario.userStatus());
            });
        });

        etapa("GET /user/login: retorna sessao e headers de controle", () -> {
            Response resposta = userClient.login(usuario.username(), usuario.password())
                    .then().spec(ResponseSpecs.ok())
                    .extract().response();

            log.info("Sessao: X-Rate-Limit={} X-Expires-After={}",
                    resposta.header(Headers.X_RATE_LIMIT), resposta.header(Headers.X_EXPIRES_AFTER));
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(resposta.asString()).as("mensagem").contains(Messages.USER_LOGGED_IN);
                soft.assertThat(resposta.header(Headers.X_RATE_LIMIT)).as(Headers.X_RATE_LIMIT)
                        .isNotBlank().containsOnlyDigits();
                soft.assertThat(resposta.header(Headers.X_EXPIRES_AFTER)).as(Headers.X_EXPIRES_AFTER)
                        .isNotBlank();
            });
        });

        etapa("GET /user/logout: encerra a sessao", () -> {
            String corpo = userClient.logout()
                    .then().spec(ResponseSpecs.ok())
                    .extract().asString();
            assertThat(corpo).contains(Messages.USER_LOGGED_OUT);
        });
    }

    @Test
    @Tag("regressao")
    @Story("GET - Consulta de usuario")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET - Deve retornar 404 ao consultar usuario inexistente")
    void naoDeveConsultarUsuarioInexistente() {
        String username = "qa_inexistente_" + System.nanoTime();

        etapa("GET /user/{username} inexistente retorna 404 com mensagem", () -> {
            String corpo = userClient.buscarPorUsername(username)
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.USER_NOT_FOUND);
        });
    }

    // ==================================================================
    // PUT
    // ==================================================================

    @Test
    @Tag("smoke")
    @Story("PUT - Atualizacao de usuario")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("PUT - Deve atualizar todos os campos editaveis do usuario e persistir a alteracao")
    @Description("""
            Altera firstName, lastName, email, password, phone e userStatus via PUT /user/{username},
            mantendo id e username. Confirma a persistencia via GET.""")
    void deveAtualizarUsuario() {
        User original = criarUsuario();
        User alterado = UserFactory.usuarioAlterado(original);

        etapa("PUT /user/{username} com todos os campos alterados retorna 200", () ->
                userClient.atualizar(original.username(), alterado).then().spec(ResponseSpecs.ok()));

        etapa("GET /user/{username} confirma cada campo alterado", () -> {
            User consultado = userClient.buscarPorUsername(original.username())
                    .then().spec(ResponseSpecs.okJson())
                    .body(matchesJsonSchemaInClasspath(SCHEMA_USER))
                    .extract().as(User.class);

            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(consultado.id()).as("id nao muda").isEqualTo(original.id());
                soft.assertThat(consultado.username()).as("username nao muda").isEqualTo(original.username());
                soft.assertThat(consultado.firstName()).as("firstName").isEqualTo(alterado.firstName())
                        .isNotEqualTo(original.firstName());
                soft.assertThat(consultado.lastName()).as("lastName").isEqualTo(alterado.lastName())
                        .isNotEqualTo(original.lastName());
                soft.assertThat(consultado.email()).as("email").isEqualTo(alterado.email())
                        .isNotEqualTo(original.email());
                soft.assertThat(consultado.password()).as("password").isEqualTo(alterado.password());
                soft.assertThat(consultado.phone()).as("phone").isEqualTo(alterado.phone())
                        .isNotEqualTo(original.phone());
                soft.assertThat(consultado.userStatus()).as("userStatus").isEqualTo(alterado.userStatus())
                        .isNotEqualTo(original.userStatus());
            });
        });
    }

    @Test
    @Tag("regressao")
    @Story("PUT - Atualizacao de usuario")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("PUT - Deve retornar 404 ao atualizar usuario inexistente sem criar o registro")
    void naoDeveAtualizarUsuarioInexistente() {
        User fantasma = UserFactory.usuarioValido();
        registrarUsuario(fantasma.username());

        etapa("PUT /user/{username} inexistente retorna 404", () -> {
            String corpo = userClient.atualizar(fantasma.username(), fantasma)
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.USER_NOT_FOUND);
        });

        etapa("GET /user/{username} confirma que o PUT nao criou o usuario", () ->
                userClient.buscarPorUsername(fantasma.username()).then().spec(ResponseSpecs.notFound()));
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    @Test
    @Tag("smoke")
    @Story("DELETE - Remocao de usuario")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE - Deve remover o usuario e impedir consulta e atualizacao posteriores")
    @Description("""
            Remove o usuario via DELETE /user/{username} e valida que GET e PUT passam a retornar 404.
            Valida tambem que o DELETE repetido e idempotente.""")
    void deveRemoverUsuario() {
        User usuario = criarUsuario();

        etapa("DELETE /user/{username} retorna 200", () ->
                userClient.remover(usuario.username()).then().spec(ResponseSpecs.ok()));

        etapa("GET /user/{username} retorna 404 apos a remocao", () -> {
            String corpo = userClient.buscarPorUsername(usuario.username())
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.USER_NOT_FOUND);
        });

        etapa("PUT /user/{username} apos a remocao retorna 404", () ->
                userClient.atualizar(usuario.username(), UserFactory.usuarioAlterado(usuario))
                        .then().spec(ResponseSpecs.notFound()));

        etapa("DELETE repetido no mesmo username e idempotente (200)", () ->
                userClient.remover(usuario.username()).then().spec(ResponseSpecs.ok()));
    }

    // ==================================================================
    // Apoio
    // ==================================================================

    private User criarUsuario() {
        User usuario = UserFactory.usuarioValido();
        return etapaComRetorno("Pre-condicao: cadastrar usuario " + usuario.username(), () -> {
            registrarUsuario(usuario.username());
            userClient.cadastrar(usuario).then().spec(ResponseSpecs.okJson());
            return usuario;
        });
    }
}
