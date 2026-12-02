package br.com.petstore.steps;

import br.com.petstore.clients.PetClient;
import br.com.petstore.constants.Messages;
import br.com.petstore.context.ScenarioContext;
import br.com.petstore.factory.IdGenerator;
import br.com.petstore.factory.PetFactory;
import br.com.petstore.models.enums.PetStatus;
import br.com.petstore.models.request.Pet;
import br.com.petstore.models.request.Tag;
import br.com.petstore.specs.ResponseSpecs;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps do recurso /pet.
 */
public class PetSteps {

    private static final Logger LOG = LoggerFactory.getLogger(PetSteps.class);

    private final ScenarioContext ctx;
    private final PetClient petClient;

    public PetSteps(ScenarioContext ctx) {
        this.ctx = ctx;
        this.petClient = ctx.petClient();
    }

    // ==================================================================
    // Dado
    // ==================================================================

    @Dado("que existe um pet cadastrado com status {string}")
    public void queExisteUmPetCadastradoComStatus(String status) {
        Pet pet = PetFactory.petComStatus(PetStatus.from(status));
        ctx.registrarPet(pet.id());
        ctx.exigirSucesso("cadastrar pet " + pet.id(), petClient.cadastrar(pet));
        ctx.setPet(pet);
        LOG.info("Pet cadastrado: id={} nome='{}' status={} tag={}", pet.id(), pet.name(), pet.status(),
                PetFactory.tagUnica(pet.id()));
    }

    @Dado("o pet foi removido")
    public void oPetFoiRemovido() {
        ctx.exigirSucesso("remover pet " + ctx.pet().id(), petClient.remover(ctx.pet().id()));
    }

    // ==================================================================
    // Quando
    // ==================================================================

    @Quando("consulto o pet pelo ID")
    public void consultoOPetPeloId() {
        long id = ctx.pet().id();
        ctx.registrarResposta("GET /pet/" + id, petClient.buscarPorId(id));
    }

    @Quando("consulto o pet pelo ID {string}")
    public void consultoOPetPeloIdInformado(String id) {
        ctx.registrarResposta("GET /pet/" + id, petClient.buscarPorId(id));
    }

    @Quando("consulto um pet com ID inexistente")
    public void consultoUmPetComIdInexistente() {
        long id = IdGenerator.idInexistente();
        LOG.info("ID inexistente gerado: {}", id);
        ctx.registrarResposta("GET /pet/" + id, petClient.buscarPorId(id));
    }

    @Quando("consulto os pets com status {string}")
    public void consultoOsPetsComStatus(String status) {
        ctx.registrarResposta("GET /pet/findByStatus?status=" + status, petClient.buscarPorStatus(status));
    }

    @Quando("consulto os pets pela tag exclusiva do pet")
    public void consultoOsPetsPelaTagExclusivaDoPet() {
        String tag = PetFactory.tagUnica(ctx.pet().id());
        ctx.registrarResposta("GET /pet/findByTags?tags=" + tag, petClient.buscarPorTags(tag));
    }

    @Quando("atualizo todos os campos do pet para o status {string}")
    public void atualizoTodosOsCamposDoPetParaOStatus(String status) {
        Pet original = ctx.pet();
        Pet alterado = new Pet(
                original.id(),
                PetFactory.novoNome(),
                PetFactory.CATEGORIA_GATO,
                List.of("https://petstore.qa/fotos/" + original.id() + "-a.png",
                        "https://petstore.qa/fotos/" + original.id() + "-b.png"),
                List.of(new Tag(original.id(), PetFactory.tagUnica(original.id())),
                        new Tag(original.id() + 1, "atualizado")),
                PetStatus.from(status));
        ctx.setPetEnviado(alterado);
        LOG.info("Pet alterado: nome '{}' -> '{}' | categoria {} -> {} | status {} -> {}",
                original.name(), alterado.name(), original.category().name(), alterado.category().name(),
                original.status(), alterado.status());
        ctx.registrarResposta("PUT /pet (id=" + original.id() + ")", petClient.atualizar(alterado));
    }

    @Quando("atualizo um pet com ID inexistente")
    public void atualizoUmPetComIdInexistente() {
        long id = IdGenerator.idInexistente();
        Pet fantasma = new Pet(id, "fantasma", PetFactory.CATEGORIA_CACHORRO,
                List.of("https://petstore.qa/fotos/fantasma.png"), null, PetStatus.AVAILABLE);
        // Registrado para limpeza caso a API crie o registro indevidamente
        ctx.registrarPet(id);
        ctx.setPet(fantasma);
        ctx.registrarResposta("PUT /pet (id inexistente=" + id + ")", petClient.atualizar(fantasma));
    }

    @Quando("atualizo o nome do pet para {string}")
    public void atualizoONomeDoPetPara(String nome) {
        Pet pet = ctx.pet();
        ctx.registrarResposta("PUT /pet (id=" + pet.id() + ", name=" + nome + ")",
                petClient.atualizar(pet.withName(nome)));
    }

    @Quando("removo o pet")
    public void removoOPet() {
        long id = ctx.pet().id();
        ctx.registrarResposta("DELETE /pet/" + id, petClient.remover(id));
    }

    // ==================================================================
    // Entao
    // ==================================================================

    @Entao("os dados do pet retornado devem ser iguais aos cadastrados")
    public void osDadosDoPetRetornadoDevemSerIguaisAosCadastrados() {
        Pet esperado = ctx.pet();
        Pet consultado = ctx.resposta().as(Pet.class);
        LOG.info("Comparando pet retornado com o cadastrado: {}", consultado);
        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(consultado.id()).as("id").isEqualTo(esperado.id());
            soft.assertThat(consultado.name()).as("name").isEqualTo(esperado.name());
            soft.assertThat(consultado.status()).as("status").isEqualTo(esperado.status());
            soft.assertThat(consultado.category()).as("category")
                    .usingRecursiveComparison().isEqualTo(esperado.category());
            soft.assertThat(consultado.photoUrls()).as("photoUrls")
                    .containsExactlyElementsOf(esperado.photoUrls());
            soft.assertThat(consultado.tags()).as("tags")
                    .usingRecursiveFieldByFieldElementComparator()
                    .containsExactlyElementsOf(esperado.tags());
        });
    }

    @Entao("a lista deve conter o pet cadastrado")
    public void aListaDeveConterOPetCadastrado() {
        List<Pet> pets = listaDaResposta();
        LOG.info("Lista retornou {} pet(s); procurando o pet {}", pets.size(), ctx.pet().id());
        assertThat(pets).extracting(Pet::id).as("lista contem o pet cadastrado").contains(ctx.pet().id());
    }

    @Entao("todos os pets da lista devem ter o status {string}")
    public void todosOsPetsDaListaDevemTerOStatus(String status) {
        List<Pet> pets = listaDaResposta();
        assertThat(pets).as("lista").isNotEmpty();
        assertThat(pets).extracting(Pet::status).as("apenas o status filtrado")
                .containsOnly(PetStatus.from(status));
    }

    @Entao("a lista deve conter somente o pet cadastrado")
    public void aListaDeveConterSomenteOPetCadastrado() {
        List<Pet> pets = listaDaResposta();
        LOG.info("Lista retornou os IDs {}", pets.stream().map(Pet::id).toList());
        assertThat(pets).extracting(Pet::id).containsExactly(ctx.pet().id());
    }

    @Entao("a resposta do PUT deve refletir os dados enviados")
    public void aRespostaDoPutDeveRefletirOsDadosEnviados() {
        Pet resposta = ctx.resposta().as(Pet.class);
        assertThat(resposta).usingRecursiveComparison().isEqualTo(ctx.petEnviado());
    }

    @Entao("a consulta do pet pelo ID deve retornar os dados atualizados")
    public void aConsultaDoPetPeloIdDeveRetornarOsDadosAtualizados() {
        Pet original = ctx.pet();
        Pet alterado = ctx.petEnviado();
        Response resposta = petClient.buscarPorId(original.id());
        ctx.validar("GET /pet/" + original.id(), resposta, ResponseSpecs.okJson(), 200);
        Pet consultado = resposta.as(Pet.class);
        LOG.info("Pet persistido: {}", consultado);

        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(consultado.id()).as("id nao muda").isEqualTo(original.id());
            soft.assertThat(consultado.name()).as("name").isEqualTo(alterado.name())
                    .isNotEqualTo(original.name());
            soft.assertThat(consultado.status()).as("status").isEqualTo(alterado.status());
            soft.assertThat(consultado.category()).as("category")
                    .usingRecursiveComparison().isEqualTo(alterado.category());
            soft.assertThat(consultado.photoUrls()).as("photoUrls").hasSize(2)
                    .containsExactlyElementsOf(alterado.photoUrls());
            soft.assertThat(consultado.tags()).as("tags").extracting(Tag::name)
                    .containsExactly(PetFactory.tagUnica(original.id()), "atualizado");
        });
    }

    @Entao("o pet deve constar na busca por status {string}")
    public void oPetDeveConstarNaBuscaPorStatus(String status) {
        assertThat(idsPorStatus(status)).as("findByStatus=" + status).contains(ctx.pet().id());
    }

    @Entao("o pet nao deve constar na busca por status {string}")
    public void oPetNaoDeveConstarNaBuscaPorStatus(String status) {
        assertThat(idsPorStatus(status)).as("findByStatus=" + status).doesNotContain(ctx.pet().id());
    }

    @Entao("a busca pela tag exclusiva do pet deve retornar lista vazia")
    public void aBuscaPelaTagExclusivaDoPetDeveRetornarListaVazia() {
        String tag = PetFactory.tagUnica(ctx.pet().id());
        Response resposta = petClient.buscarPorTags(tag);
        ctx.validar("GET /pet/findByTags?tags=" + tag, resposta, ResponseSpecs.okJson(), 200);
        List<Pet> pets = resposta.as(new TypeRef<>() {
        });
        assertThat(pets).as("findByTags=" + tag).isEmpty();
    }

    @Entao("o pet nao deve mais existir na base")
    public void oPetNaoDeveMaisExistirNaBase() {
        long id = ctx.pet().id();
        Response resposta = petClient.buscarPorId(id);
        ctx.validar("GET /pet/" + id + " (esperado inexistente)", resposta, ResponseSpecs.notFound(), 404);
        assertThat(resposta.asString()).contains(Messages.PET_NOT_FOUND);
        LOG.info("Pet {} nao existe na base (404)", id);
    }

    // ==================================================================
    // Apoio
    // ==================================================================

    private List<Pet> listaDaResposta() {
        return ctx.resposta().as(new TypeRef<>() {
        });
    }

    private List<Long> idsPorStatus(String status) {
        Response resposta = petClient.buscarPorStatus(status);
        ctx.validar("GET /pet/findByStatus?status=" + status, resposta, ResponseSpecs.okJson(), 200);
        List<Pet> pets = resposta.as(new TypeRef<>() {
        });
        LOG.info("findByStatus={} retornou {} pet(s)", status, pets.size());
        return pets.stream().map(Pet::id).toList();
    }
}
