package br.com.petstore.steps;

import br.com.petstore.clients.UserClient;
import br.com.petstore.constants.Messages;
import br.com.petstore.context.ScenarioContext;
import br.com.petstore.factory.UserFactory;
import br.com.petstore.models.request.User;
import br.com.petstore.specs.ResponseSpecs;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps do recurso /user.
 */
public class UserSteps {

    private static final Logger LOG = LoggerFactory.getLogger(UserSteps.class);
    private static final String SCHEMA_USER = "schemas/user-schema.json";

    private final ScenarioContext ctx;
    private final UserClient userClient;

    public UserSteps(ScenarioContext ctx) {
        this.ctx = ctx;
        this.userClient = ctx.userClient();
    }

    // ==================================================================
    // Dado
    // ==================================================================

    @Dado("que existe um usuario cadastrado")
    public void queExisteUmUsuarioCadastrado() {
        User usuario = UserFactory.usuarioValido();
        ctx.registrarUsuario(usuario.username());
        ctx.exigirSucesso("cadastrar usuario " + usuario.username(), userClient.cadastrar(usuario));
        ctx.setUsuario(usuario);
        LOG.info("Usuario cadastrado: id={} username={} email={} userStatus={}", usuario.id(), usuario.username(),
                usuario.email(), usuario.userStatus());
    }

    @Dado("o usuario esta logado")
    public void oUsuarioEstaLogado() {
        User usuario = ctx.usuario();
        ctx.exigirSucesso("login do usuario " + usuario.username(),
                userClient.login(usuario.username(), usuario.password()));
    }

    @Dado("o usuario foi removido")
    public void oUsuarioFoiRemovido() {
        String username = ctx.usuario().username();
        ctx.exigirSucesso("remover usuario " + username, userClient.remover(username));
    }

    // ==================================================================
    // Quando
    // ==================================================================

    @Quando("consulto o usuario pelo username")
    public void consultoOUsuarioPeloUsername() {
        String username = ctx.usuario().username();
        ctx.registrarResposta("GET /user/" + username, userClient.buscarPorUsername(username));
    }

    @Quando("consulto um usuario inexistente")
    public void consultoUmUsuarioInexistente() {
        String username = "qa_inexistente_" + System.nanoTime();
        LOG.info("Username inexistente gerado: {}", username);
        ctx.registrarResposta("GET /user/" + username, userClient.buscarPorUsername(username));
    }

    @Quando("faco login com as credenciais do usuario")
    public void facoLoginComAsCredenciaisDoUsuario() {
        User usuario = ctx.usuario();
        ctx.registrarResposta("GET /user/login (username=" + usuario.username() + ")",
                userClient.login(usuario.username(), usuario.password()));
    }

    @Quando("faco logout")
    public void facoLogout() {
        ctx.registrarResposta("GET /user/logout", userClient.logout());
    }

    @Quando("atualizo todos os campos editaveis do usuario")
    public void atualizoTodosOsCamposEditaveisDoUsuario() {
        User original = ctx.usuario();
        User alterado = UserFactory.usuarioAlterado(original);
        ctx.setUsuarioEnviado(alterado);
        LOG.info("Usuario alterado: firstName '{}' -> '{}' | email {} -> {} | userStatus {} -> {}",
                original.firstName(), alterado.firstName(), original.email(), alterado.email(),
                original.userStatus(), alterado.userStatus());
        ctx.registrarResposta("PUT /user/" + original.username(), userClient.atualizar(original.username(), alterado));
    }

    @Quando("atualizo um usuario inexistente")
    public void atualizoUmUsuarioInexistente() {
        User fantasma = UserFactory.usuarioValido();
        // Registrado para limpeza caso a API crie o registro indevidamente
        ctx.registrarUsuario(fantasma.username());
        ctx.setUsuario(fantasma);
        ctx.registrarResposta("PUT /user/" + fantasma.username() + " (inexistente)",
                userClient.atualizar(fantasma.username(), fantasma));
    }

    @Quando("removo o usuario")
    public void removoOUsuario() {
        String username = ctx.usuario().username();
        ctx.registrarResposta("DELETE /user/" + username, userClient.remover(username));
    }

    // ==================================================================
    // Entao
    // ==================================================================

    @Entao("os dados do usuario retornado devem ser iguais aos cadastrados")
    public void osDadosDoUsuarioRetornadoDevemSerIguaisAosCadastrados() {
        User esperado = ctx.usuario();
        User consultado = ctx.resposta().as(User.class);
        LOG.info("Comparando usuario retornado com o cadastrado: username={}", consultado.username());
        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(consultado.id()).as("id").isEqualTo(esperado.id());
            soft.assertThat(consultado.username()).as("username").isEqualTo(esperado.username());
            soft.assertThat(consultado.firstName()).as("firstName").isEqualTo(esperado.firstName());
            soft.assertThat(consultado.lastName()).as("lastName").isEqualTo(esperado.lastName());
            soft.assertThat(consultado.email()).as("email").isEqualTo(esperado.email());
            soft.assertThat(consultado.password()).as("password").isEqualTo(esperado.password());
            soft.assertThat(consultado.phone()).as("phone").isEqualTo(esperado.phone());
            soft.assertThat(consultado.userStatus()).as("userStatus").isEqualTo(esperado.userStatus());
        });
    }

    @Entao("o header {string} deve conter somente digitos")
    public void oHeaderDeveConterSomenteDigitos(String header) {
        String valor = ctx.resposta().header(header);
        LOG.info("Header {}={}", header, valor);
        assertThat(valor).as(header).isNotBlank().containsOnlyDigits();
    }

    @Entao("o header {string} deve estar preenchido")
    public void oHeaderDeveEstarPreenchido(String header) {
        String valor = ctx.resposta().header(header);
        LOG.info("Header {}={}", header, valor);
        assertThat(valor).as(header).isNotBlank();
    }

    @Entao("a consulta do usuario deve retornar os dados atualizados")
    public void aConsultaDoUsuarioDeveRetornarOsDadosAtualizados() {
        User original = ctx.usuario();
        User alterado = ctx.usuarioEnviado();
        Response resposta = userClient.buscarPorUsername(original.username());
        ctx.validar("GET /user/" + original.username(), resposta, ResponseSpecs.okJson(), 200);
        resposta.then().body(matchesJsonSchemaInClasspath(SCHEMA_USER));
        User consultado = resposta.as(User.class);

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
    }

    @Entao("o usuario nao deve mais existir na base")
    public void oUsuarioNaoDeveMaisExistirNaBase() {
        String username = ctx.usuario().username();
        Response resposta = userClient.buscarPorUsername(username);
        ctx.validar("GET /user/" + username + " (esperado inexistente)", resposta, ResponseSpecs.notFound(), 404);
        assertThat(resposta.asString()).contains(Messages.USER_NOT_FOUND);
        LOG.info("Usuario {} nao existe na base (404)", username);
    }
}
