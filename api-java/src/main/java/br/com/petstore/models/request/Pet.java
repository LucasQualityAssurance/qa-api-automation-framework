package br.com.petstore.models.request;

import br.com.petstore.models.enums.PetStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Schema Pet. Campos obrigatorios no contrato: name e photoUrls.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record Pet(
        Long id,
        String name,
        Category category,
        List<String> photoUrls,
        List<Tag> tags,
        PetStatus status) {

    // Copias imutaveis usadas nos cenarios de atualizacao
    public Pet withName(String newName) {
        return new Pet(id, newName, category, photoUrls, tags, status);
    }

    public Pet withStatus(PetStatus newStatus) {
        return new Pet(id, name, category, photoUrls, tags, newStatus);
    }
}
