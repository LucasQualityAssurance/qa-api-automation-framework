package br.com.petstore.context;

import br.com.petstore.clients.PetClient;
import br.com.petstore.clients.StoreClient;
import br.com.petstore.clients.UserClient;
import br.com.petstore.models.request.Order;
import br.com.petstore.models.request.Pet;
import br.com.petstore.models.request.User;
import br.com.petstore.specs.ResponseSpecs;
import br.com.petstore.support.LogUtils;
import io.restassured.response.Response;
import io.restassured.specification.ResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Estado compartilhado entre os steps de um mesmo cenario.
 * <p>
 * Criado pelo PicoContainer no inicio de cada cenario e descartado no fim, por isso
 * cenarios paralelos nunca compartilham dados. Guarda:
 * <ul>
 *     <li>os clients da API;</li>
 *     <li>a ultima requisicao executada e a sua resposta (validadas pelos steps "Entao");</li>
 *     <li>a massa do cenario (pet, pedido, usuario) e o registro do que deve ser limpo no fim.</li>
 * </ul>
 */
public class ScenarioContext {

    private static final Logger LOG = LoggerFactory.getLogger("Contexto");

    private final PetClient petClient = new PetClient();
    private final StoreClient storeClient = new StoreClient();
    private final UserClient userClient = new UserClient();

    // Ultima requisicao executada no passo "Quando"
    private String requisicao;
    private Response resposta;

    // Massa do cenario
    private Pet pet;
    private Pet petEnviado;
    private Order pedido;
    private User usuario;
    private User usuarioEnviado;
    private Integer inventarioAntes;

    // Registro da massa para limpeza no fim do cenario
    private final List<Long> petsCriados = new ArrayList<>();
    private final List<Long> pedidosCriados = new ArrayList<>();
    private final List<String> usuariosCriados = new ArrayList<>();

    // ------------------------------------------------------------------
    // Clients
    // ------------------------------------------------------------------

    public PetClient petClient() {
        return petClient;
    }

    public StoreClient storeClient() {
        return storeClient;
    }

    public UserClient userClient() {
        return userClient;
    }

    // ------------------------------------------------------------------
    // Requisicao / resposta
    // ------------------------------------------------------------------

    /**
     * Guarda a resposta da acao do passo "Quando" para ser validada nos passos seguintes.
     */
    public Response registrarResposta(String descricao, Response response) {
        this.requisicao = descricao;
        this.resposta = response;
        LOG.info("Resposta registrada: {} -> HTTP {} em {} ms", descricao, response.statusCode(), response.time());
        return response;
    }

    public Response resposta() {
        if (resposta == null) {
            throw new IllegalStateException(
                    "Nenhuma requisicao foi executada neste cenario: falta um passo 'Quando' antes da validacao");
        }
        return resposta;
    }

    public String requisicao() {
        return requisicao;
    }

    /**
     * Valida a resposta contra a spec esperada. Em caso de falha registra o corpo no log
     * e relanca o erro identificando qual requisicao falhou.
     */
    public void validar(String descricao, Response response, ResponseSpecification spec, int statusEsperado) {
        if (response.statusCode() != statusEsperado) {
            LOG.error("Status inesperado em '{}': esperado {} mas recebido {} | corpo: {}", descricao,
                    statusEsperado, response.statusCode(), LogUtils.resumir(response.asString()));
        }
        try {
            response.then().spec(spec);
        } catch (AssertionError e) {
            throw new AssertionError(descricao + " -> " + e.getMessage().trim(), e);
        }
    }

    /**
     * Garante o sucesso (HTTP 200) de uma pre-condicao (passos "Dado").
     * Uma falha aqui indica problema de ambiente/massa, e nao do comportamento validado.
     */
    public Response exigirSucesso(String descricao, Response response) {
        validar("Pre-condicao falhou: " + descricao, response, ResponseSpecs.ok(), 200);
        LOG.info("Pre-condicao OK: {}", descricao);
        return response;
    }

    // ------------------------------------------------------------------
    // Massa do cenario
    // ------------------------------------------------------------------

    public Pet pet() {
        return exigir(pet, "pet", "Dado que existe um pet cadastrado ...");
    }

    public void setPet(Pet pet) {
        this.pet = pet;
    }

    public Pet petEnviado() {
        return exigir(petEnviado, "pet enviado no PUT", "Quando atualizo todos os campos do pet ...");
    }

    public void setPetEnviado(Pet petEnviado) {
        this.petEnviado = petEnviado;
    }

    public Order pedido() {
        return exigir(pedido, "pedido", "Dado que existe um pedido cadastrado ...");
    }

    public void setPedido(Order pedido) {
        this.pedido = pedido;
    }

    public User usuario() {
        return exigir(usuario, "usuario", "Dado que existe um usuario cadastrado");
    }

    public void setUsuario(User usuario) {
        this.usuario = usuario;
    }

    public User usuarioEnviado() {
        return exigir(usuarioEnviado, "usuario enviado no PUT", "Quando atualizo todos os campos editaveis do usuario");
    }

    public void setUsuarioEnviado(User usuarioEnviado) {
        this.usuarioEnviado = usuarioEnviado;
    }

    public int inventarioAntes() {
        return exigir(inventarioAntes, "quantidade inicial do inventario",
                "Dado que a quantidade do inventario no status ... foi registrada");
    }

    public void setInventarioAntes(int quantidade) {
        this.inventarioAntes = quantidade;
    }

    private static <T> T exigir(T valor, String nome, String passoEsperado) {
        if (valor == null) {
            throw new IllegalStateException(
                    "O cenario nao possui " + nome + ". Verifique se o passo '" + passoEsperado + "' foi executado.");
        }
        return valor;
    }

    // ------------------------------------------------------------------
    // Registro e limpeza da massa
    // ------------------------------------------------------------------

    public void registrarPet(Long petId) {
        petsCriados.add(petId);
        LOG.debug("Massa registrada para limpeza: pet {}", petId);
    }

    public void registrarPedido(Long orderId) {
        pedidosCriados.add(orderId);
        LOG.debug("Massa registrada para limpeza: pedido {}", orderId);
    }

    public void registrarUsuario(String username) {
        usuariosCriados.add(username);
        LOG.debug("Massa registrada para limpeza: usuario {}", username);
    }

    public void limparMassa() {
        if (pedidosCriados.isEmpty() && petsCriados.isEmpty() && usuariosCriados.isEmpty()) {
            return;
        }
        LOG.info("Limpeza da massa: pedidos={} pets={} usuarios={}", pedidosCriados, petsCriados, usuariosCriados);
        limpar("pedido", pedidosCriados, storeClient::removerPedido);
        limpar("pet", petsCriados, petClient::remover);
        limpar("usuario", usuariosCriados, userClient::remover);
    }

    // A limpeza nunca deve derrubar o cenario: falhas sao apenas registradas no log
    private <T> void limpar(String tipo, List<T> itens, Consumer<T> remocao) {
        for (T item : itens) {
            try {
                remocao.accept(item);
                LOG.debug("Massa removida: {} {}", tipo, item);
            } catch (Exception e) {
                LOG.warn("Nao foi possivel remover {} {}: {}", tipo, item, e.getMessage());
            }
        }
        itens.clear();
    }

    // ------------------------------------------------------------------
    // Diagnostico (anexado ao relatorio quando o cenario falha)
    // ------------------------------------------------------------------

    public String diagnostico() {
        StringBuilder sb = new StringBuilder();
        sb.append("Ultima requisicao : ").append(requisicao == null ? "(nenhuma)" : requisicao).append('\n');
        if (resposta != null) {
            sb.append("Ultima resposta   : HTTP ").append(resposta.statusCode())
                    .append(" em ").append(resposta.time()).append(" ms")
                    .append(" | Content-Type: ").append(resposta.contentType()).append('\n');
            sb.append("Corpo da resposta : ").append(LogUtils.resumir(resposta.asString())).append('\n');
        }
        sb.append("Pet               : ").append(pet == null ? "-" : "id=" + pet.id() + " status=" + pet.status()).append('\n');
        sb.append("Pedido            : ").append(pedido == null ? "-"
                : "id=" + pedido.id() + " petId=" + pedido.petId() + " status=" + pedido.status()
                + " quantity=" + pedido.quantity()).append('\n');
        sb.append("Usuario           : ").append(usuario == null ? "-" : usuario.username()).append('\n');
        sb.append("Inventario antes  : ").append(inventarioAntes == null ? "-" : inventarioAntes).append('\n');
        sb.append("Massa a remover   : pedidos=").append(pedidosCriados)
                .append(" pets=").append(petsCriados)
                .append(" usuarios=").append(usuariosCriados);
        return sb.toString();
    }
}
