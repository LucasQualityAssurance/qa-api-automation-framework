package br.com.petstore.tests.pet;

import br.com.petstore.base.BaseTest;
import br.com.petstore.constants.Messages;
import br.com.petstore.factory.IdGenerator;
import br.com.petstore.factory.PetFactory;
import br.com.petstore.models.enums.PetStatus;
import br.com.petstore.models.request.Pet;
import br.com.petstore.models.request.Tag;
import br.com.petstore.specs.ResponseSpecs;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

@Epic("Petstore API")
@Feature("Pet")
@DisplayName("Pet - GET, PUT e DELETE")
class PetTest extends BaseTest {

    private static final String SCHEMA_PET = "schemas/pet-schema.json";
    private static final String SCHEMA_LISTA_PET = "schemas/pet-list-schema.json";

    // ==================================================================
    // GET
    // ==================================================================

    @Test
    @org.junit.jupiter.api.Tag("smoke")
    @Story("GET - Consulta de pet")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("GET - Deve consultar o pet por ID, status e tag validando contrato e todos os campos")
    @Description("""
            Valida GET /pet/{petId}, GET /pet/findByStatus e GET /pet/findByTags:
            status HTTP, content-type, SLA, JSON Schema e o valor de cada campo do pet.""")
    void deveConsultarPet() {
        Pet pet = criarPet(PetFactory.petComStatus(PetStatus.PENDING));

        etapa("GET /pet/{petId}: valida contrato e todos os campos", () -> {
            Response resposta = petClient.buscarPorId(pet.id())
                    .then().spec(ResponseSpecs.okJson())
                    .body(matchesJsonSchemaInClasspath(SCHEMA_PET))
                    .extract().response();

            Pet consultado = resposta.as(Pet.class);
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(resposta.contentType()).as("Content-Type").contains("application/json");
                soft.assertThat(consultado.id()).as("id").isEqualTo(pet.id());
                soft.assertThat(consultado.name()).as("name").isEqualTo(pet.name());
                soft.assertThat(consultado.status()).as("status").isEqualTo(PetStatus.PENDING);
                soft.assertThat(consultado.category()).as("category")
                        .usingRecursiveComparison().isEqualTo(pet.category());
                soft.assertThat(consultado.photoUrls()).as("photoUrls")
                        .containsExactlyElementsOf(pet.photoUrls());
                soft.assertThat(consultado.tags()).as("tags")
                        .usingRecursiveFieldByFieldElementComparator()
                        .containsExactlyElementsOf(pet.tags());
            });
        });

        etapa("GET /pet/findByStatus: retorna o pet e somente pets com o status filtrado", () -> {
            List<Pet> pets = petClient.buscarPorStatus(PetStatus.PENDING)
                    .then().spec(ResponseSpecs.okJson())
                    .body(matchesJsonSchemaInClasspath(SCHEMA_LISTA_PET))
                    .extract().as(new TypeRef<>() {
                    });

            log.info("{} pet(s) com status {}", pets.size(), PetStatus.PENDING);
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(pets).as("lista").isNotEmpty();
                soft.assertThat(pets).extracting(Pet::id).as("contem o pet criado").contains(pet.id());
                soft.assertThat(pets).extracting(Pet::status).as("apenas status filtrado")
                        .containsOnly(PetStatus.PENDING);
            });
        });

        etapa("GET /pet/findByTags: a tag exclusiva retorna somente o pet criado", () -> {
            List<Pet> pets = petClient.buscarPorTags(PetFactory.tagUnica(pet.id()))
                    .then().spec(ResponseSpecs.okJson())
                    .extract().as(new TypeRef<>() {
                    });

            assertThat(pets).extracting(Pet::id).containsExactly(pet.id());
        });
    }

    @Test
    @org.junit.jupiter.api.Tag("regressao")
    @Story("GET - Consulta de pet")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET - Deve rejeitar consultas invalidas com 404 e 400")
    @Description("Pet inexistente (404), ID nao numerico (400) e status fora do enum (400).")
    void deveRejeitarConsultasInvalidas() {
        etapa("GET /pet/{petId} com ID inexistente retorna 404", () -> {
            String corpo = petClient.buscarPorId(IdGenerator.idInexistente())
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.PET_NOT_FOUND);
        });

        etapa("GET /pet/{petId} com ID nao numerico retorna 400", () -> {
            String corpo = petClient.buscarPorId("abc")
                    .then().spec(ResponseSpecs.badRequest())
                    .extract().asString();
            assertThat(corpo).contains(Messages.INPUT_ERROR).contains("abc");
        });

        etapa("GET /pet/findByStatus com status invalido retorna 400", () -> {
            String corpo = petClient.buscarPorStatus("inexistente")
                    .then().spec(ResponseSpecs.badRequest())
                    .extract().asString();
            assertThat(corpo).contains(Messages.INPUT_ERROR).contains("available, pending, sold");
        });
    }

    // ==================================================================
    // PUT
    // ==================================================================

    @Test
    @org.junit.jupiter.api.Tag("smoke")
    @Story("PUT - Atualizacao de pet")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("PUT - Deve atualizar todos os campos do pet e persistir a alteracao")
    @Description("""
            Altera nome, categoria, fotos, tags e status via PUT /pet.
            Valida a resposta do PUT e, em seguida, confirma a persistencia via GET.""")
    void deveAtualizarPet() {
        Pet original = criarPet(PetFactory.petComStatus(PetStatus.AVAILABLE));

        Pet alterado = new Pet(
                original.id(),
                PetFactory.novoNome(),
                PetFactory.CATEGORIA_GATO,
                List.of("https://petstore.qa/fotos/" + original.id() + "-a.png",
                        "https://petstore.qa/fotos/" + original.id() + "-b.png"),
                List.of(new Tag(original.id(), PetFactory.tagUnica(original.id())),
                        new Tag(original.id() + 1, "atualizado")),
                PetStatus.SOLD);

        Pet resposta = etapaComRetorno("PUT /pet com todos os campos alterados", () ->
                petClient.atualizar(alterado)
                        .then().spec(ResponseSpecs.okJson())
                        .body(matchesJsonSchemaInClasspath(SCHEMA_PET))
                        .extract().as(Pet.class));

        etapa("Resposta do PUT reflete os dados enviados", () ->
                assertThat(resposta).usingRecursiveComparison().isEqualTo(alterado));

        etapa("GET /pet/{petId} confirma que a alteracao foi persistida", () -> {
            Pet consultado = petClient.buscarPorId(original.id())
                    .then().spec(ResponseSpecs.okJson())
                    .extract().as(Pet.class);

            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(consultado.id()).as("id nao muda").isEqualTo(original.id());
                soft.assertThat(consultado.name()).as("name").isEqualTo(alterado.name())
                        .isNotEqualTo(original.name());
                soft.assertThat(consultado.status()).as("status").isEqualTo(PetStatus.SOLD);
                soft.assertThat(consultado.category()).as("category")
                        .usingRecursiveComparison().isEqualTo(PetFactory.CATEGORIA_GATO);
                soft.assertThat(consultado.photoUrls()).as("photoUrls").hasSize(2)
                        .containsExactlyElementsOf(alterado.photoUrls());
                soft.assertThat(consultado.tags()).as("tags").extracting(Tag::name)
                        .containsExactly(PetFactory.tagUnica(original.id()), "atualizado");
            });
        });

        etapa("GET /pet/findByStatus: pet saiu de 'available' e entrou em 'sold'", () -> {
            List<Long> disponiveis = idsPorStatus(PetStatus.AVAILABLE);
            List<Long> vendidos = idsPorStatus(PetStatus.SOLD);
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(disponiveis).as("available").doesNotContain(original.id());
                soft.assertThat(vendidos).as("sold").contains(original.id());
            });
        });
    }

    @Test
    @org.junit.jupiter.api.Tag("regressao")
    @Story("PUT - Atualizacao de pet")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("PUT - Deve retornar 404 ao atualizar pet inexistente sem criar o registro")
    void naoDeveAtualizarPetInexistente() {
        long idInexistente = IdGenerator.idInexistente();
        Pet fantasma = new Pet(idInexistente, "fantasma", PetFactory.CATEGORIA_CACHORRO,
                List.of("https://petstore.qa/fotos/fantasma.png"), null, PetStatus.AVAILABLE);
        registrarPet(idInexistente);

        etapa("PUT /pet com ID inexistente retorna 404", () -> {
            String corpo = petClient.atualizar(fantasma)
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.PET_NOT_FOUND);
        });

        etapa("GET /pet/{petId} confirma que o PUT nao criou o pet", () ->
                petClient.buscarPorId(idInexistente).then().spec(ResponseSpecs.notFound()));
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    @Test
    @org.junit.jupiter.api.Tag("smoke")
    @Story("DELETE - Remocao de pet")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE - Deve remover o pet e torna-lo indisponivel em todas as consultas")
    @Description("""
            Remove o pet via DELETE /pet/{petId} e valida que ele nao e mais retornado
            por ID, por status nem por tag. Valida tambem que o DELETE repetido e idempotente.""")
    void deveRemoverPet() {
        Pet pet = criarPet(PetFactory.petComStatus(PetStatus.AVAILABLE));

        etapa("DELETE /pet/{petId} retorna 200 com mensagem de confirmacao", () -> {
            String corpo = petClient.remover(pet.id())
                    .then().spec(ResponseSpecs.ok())
                    .extract().asString();
            assertThat(corpo).contains(Messages.PET_DELETED);
        });

        etapa("GET /pet/{petId} retorna 404 apos a remocao", () -> {
            String corpo = petClient.buscarPorId(pet.id())
                    .then().spec(ResponseSpecs.notFound())
                    .extract().asString();
            assertThat(corpo).contains(Messages.PET_NOT_FOUND);
        });

        etapa("Pet removido nao aparece em findByStatus nem em findByTags", () -> {
            List<Pet> porTag = petClient.buscarPorTags(PetFactory.tagUnica(pet.id()))
                    .then().spec(ResponseSpecs.okJson())
                    .extract().as(new TypeRef<>() {
                    });
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(idsPorStatus(PetStatus.AVAILABLE)).as("findByStatus").doesNotContain(pet.id());
                soft.assertThat(porTag).as("findByTags").isEmpty();
            });
        });

        etapa("PUT /pet apos a remocao retorna 404 (registro nao existe mais)", () ->
                petClient.atualizar(pet.withName("pos-remocao")).then().spec(ResponseSpecs.notFound()));

        etapa("DELETE repetido no mesmo ID e idempotente (200)", () ->
                petClient.remover(pet.id()).then().spec(ResponseSpecs.ok()));
    }

    // ==================================================================
    // Apoio
    // ==================================================================

    private Pet criarPet(Pet pet) {
        return etapaComRetorno("Pre-condicao: cadastrar pet " + pet.id() + " (" + pet.status() + ")", () -> {
            registrarPet(pet.id());
            petClient.cadastrar(pet).then().spec(ResponseSpecs.okJson());
            return pet;
        });
    }

    private List<Long> idsPorStatus(PetStatus status) {
        List<Pet> pets = petClient.buscarPorStatus(status)
                .then().spec(ResponseSpecs.okJson())
                .extract().as(new TypeRef<>() {
                });
        return pets.stream().map(Pet::id).toList();
    }
}
