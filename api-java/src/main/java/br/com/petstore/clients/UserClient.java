package br.com.petstore.clients;

import br.com.petstore.constants.Endpoints;
import br.com.petstore.models.request.User;
import io.qameta.allure.Step;
import io.restassured.response.Response;

import java.util.List;

/**
 * Client do recurso /user.
 */
public class UserClient extends BaseClient {

    @Step("POST /user - cadastrar usuario")
    public Response cadastrar(User user) {
        return json().body(user).post(Endpoints.USER);
    }

    @Step("POST /user/createWithList - cadastrar usuarios em lote")
    public Response cadastrarEmLote(List<User> users) {
        return json().body(users).post(Endpoints.USER_CREATE_WITH_LIST);
    }

    @Step("GET /user/{username} - buscar usuario {username}")
    public Response buscarPorUsername(String username) {
        return noBody()
                .pathParam(Endpoints.PARAM_USERNAME, username)
                .get(Endpoints.USER_BY_USERNAME);
    }

    @Step("PUT /user/{username} - atualizar usuario {username}")
    public Response atualizar(String username, User user) {
        return json()
                .pathParam(Endpoints.PARAM_USERNAME, username)
                .body(user)
                .put(Endpoints.USER_BY_USERNAME);
    }

    @Step("DELETE /user/{username} - remover usuario {username}")
    public Response remover(String username) {
        return noBody()
                .pathParam(Endpoints.PARAM_USERNAME, username)
                .delete(Endpoints.USER_BY_USERNAME);
    }

    @Step("GET /user/login - login do usuario {username}")
    public Response login(String username, String password) {
        return noBody()
                .queryParam("username", username)
                .queryParam("password", password)
                .get(Endpoints.USER_LOGIN);
    }

    @Step("GET /user/logout - logout")
    public Response logout() {
        return noBody().get(Endpoints.USER_LOGOUT);
    }
}
