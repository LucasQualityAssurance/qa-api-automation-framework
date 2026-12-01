package br.com.petstore.factory;

import br.com.petstore.models.enums.PetStatus;
import br.com.petstore.models.request.Category;
import br.com.petstore.models.request.Pet;
import br.com.petstore.models.request.Tag;
import net.datafaker.Faker;

import java.util.List;
import java.util.Locale;

/**
 * Massa de dados para o recurso Pet.
 */
public final class PetFactory {

    private static final Faker FAKER = new Faker(Locale.of("pt", "BR"));

    // Categorias pre-cadastradas no Petstore (PetData)
    public static final Category CATEGORIA_CACHORRO = new Category(1L, "Dogs");
    public static final Category CATEGORIA_GATO = new Category(2L, "Cats");

    private PetFactory() {
    }

    public static Pet petValido() {
        return petComStatus(PetStatus.AVAILABLE);
    }

    public static Pet petComStatus(PetStatus status) {
        long id = IdGenerator.novoId();
        return new Pet(
                id,
                FAKER.dog().name(),
                CATEGORIA_CACHORRO,
                List.of("https://petstore.qa/fotos/" + id + ".png"),
                List.of(new Tag(id, tagUnica(id))),
                status);
    }

    // Tag exclusiva do pet, permite localizar o registro no findByTags sem ambiguidade
    public static String tagUnica(long petId) {
        return "qa-tag-" + petId;
    }

    public static String novoNome() {
        return FAKER.dog().name();
    }
}
