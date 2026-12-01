package br.com.petstore.clients;

import br.com.petstore.constants.Endpoints;
import br.com.petstore.constants.Headers;
import br.com.petstore.models.enums.PetStatus;
import br.com.petstore.models.request.Pet;
import io.qameta.allure.Step;
import io.restassured.response.Response;

/**
 * Client do recurso /pet.
 */
public class PetClient extends BaseClient {

    @Step("POST /pet - cadastrar pet")
    public Response cadastrar(Pet pet) {
        return json().body(pet).post(Endpoints.PET);
    }

    @Step("PUT /pet - atualizar pet")
    public Response atualizar(Pet pet) {
        return json().body(pet).put(Endpoints.PET);
    }

    @Step("GET /pet/{petId} - buscar pet {petId}")
    public Response buscarPorId(Object petId) {
        return noBody()
                .pathParam(Endpoints.PARAM_PET_ID, petId)
                .get(Endpoints.PET_BY_ID);
    }

    @Step("GET /pet/findByStatus - status {status}")
    public Response buscarPorStatus(String status) {
        return noBody()
                .queryParam("status", status)
                .get(Endpoints.PET_FIND_BY_STATUS);
    }

    public Response buscarPorStatus(PetStatus status) {
        return buscarPorStatus(status.value());
    }

    @Step("GET /pet/findByTags - tags {tags}")
    public Response buscarPorTags(String... tags) {
        return noBody()
                .queryParam("tags", (Object[]) tags)
                .get(Endpoints.PET_FIND_BY_TAGS);
    }

    @Step("POST /pet/{petId} - atualizar pet {petId} via form (name={name}, status={status})")
    public Response atualizarViaForm(Long petId, String name, PetStatus status) {
        return noBody()
                .pathParam(Endpoints.PARAM_PET_ID, petId)
                .queryParam("name", name)
                .queryParam("status", status.value())
                .post(Endpoints.PET_BY_ID);
    }

    @Step("DELETE /pet/{petId} - remover pet {petId}")
    public Response remover(Long petId) {
        return noBody()
                .header(Headers.API_KEY, "special-key")
                .pathParam(Endpoints.PARAM_PET_ID, petId)
                .delete(Endpoints.PET_BY_ID);
    }
}
