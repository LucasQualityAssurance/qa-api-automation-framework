package br.com.petstore.base;

import br.com.petstore.clients.PetClient;
import br.com.petstore.clients.StoreClient;
import br.com.petstore.clients.UserClient;
import br.com.petstore.extensions.AllureEnvironmentExtension;
import br.com.petstore.extensions.ApiHealthCheckExtension;
import br.com.petstore.extensions.TestLoggerExtension;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Classe base de todos os testes.
 * <p>
 * - Verifica se a API esta no ar antes de iniciar a suite.
 * - Disponibiliza os clients da API.
 * - Organiza o teste em etapas (log + step no Allure).
 * - Registra a massa criada em cada teste e a remove no teardown.
 */
@ExtendWith({AllureEnvironmentExtension.class, ApiHealthCheckExtension.class, TestLoggerExtension.class})
public abstract class BaseTest {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    protected final PetClient petClient = new PetClient();
    protected final StoreClient storeClient = new StoreClient();
    protected final UserClient userClient = new UserClient();

    private final List<Long> petsCriados = new ArrayList<>();
    private final List<Long> pedidosCriados = new ArrayList<>();
    private final List<String> usuariosCriados = new ArrayList<>();

    // ------------------------------------------------------------------
    // Etapas do teste: aparecem no log e como steps no relatorio Allure
    // ------------------------------------------------------------------

    protected void etapa(String descricao, Runnable acao) {
        log.info("ETAPA -> {}", descricao);
        Allure.step(descricao, acao::run);
    }

    protected <T> T etapaComRetorno(String descricao, Supplier<T> acao) {
        log.info("ETAPA -> {}", descricao);
        return Allure.step(descricao, acao::get);
    }

    // ------------------------------------------------------------------
    // Registro da massa para limpeza
    // ------------------------------------------------------------------

    protected void registrarPet(Long petId) {
        petsCriados.add(petId);
    }

    protected void registrarPedido(Long orderId) {
        pedidosCriados.add(orderId);
    }

    protected void registrarUsuario(String username) {
        usuariosCriados.add(username);
    }

    @AfterEach
    void limparMassa() {
        limpar("pedido", pedidosCriados, storeClient::removerPedido);
        limpar("pet", petsCriados, petClient::remover);
        limpar("usuario", usuariosCriados, userClient::remover);
    }

    // A limpeza nunca deve derrubar o teste: falhas sao apenas registradas no log
    private <T> void limpar(String tipo, List<T> itens, Consumer<T> remocao) {
        for (T item : itens) {
            try {
                remocao.accept(item);
                log.debug("Massa removida: {} {}", tipo, item);
            } catch (Exception e) {
                log.warn("Nao foi possivel remover {} {}: {}", tipo, item, e.getMessage());
            }
        }
        itens.clear();
    }
}
