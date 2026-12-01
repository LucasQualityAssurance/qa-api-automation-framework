package br.com.petstore.factory;

import br.com.petstore.models.request.User;
import net.datafaker.Faker;

import java.util.Locale;
import java.util.stream.IntStream;
import java.util.List;

/**
 * Massa de dados para o recurso User.
 */
public final class UserFactory {

    private static final Faker FAKER = new Faker(Locale.of("pt", "BR"));

    private UserFactory() {
    }

    public static User usuarioValido() {
        long id = IdGenerator.novoId();
        String username = "qa_user_" + id;
        return new User(
                id,
                username,
                FAKER.name().firstName(),
                FAKER.name().lastName(),
                username + "@petstore.qa",
                FAKER.internet().password(8, 16, true, true, true),
                FAKER.numerify("119########"),
                1);
    }

    public static List<User> usuariosValidos(int quantidade) {
        return IntStream.range(0, quantidade)
                .mapToObj(i -> usuarioValido())
                .toList();
    }

    // Mantem id e username e altera todos os demais campos
    public static User usuarioAlterado(User original) {
        return new User(
                original.id(),
                original.username(),
                FAKER.name().firstName() + " Atualizado",
                FAKER.name().lastName() + " Atualizado",
                original.username() + ".atualizado@petstore.qa",
                FAKER.internet().password(8, 16, true, true, true),
                FAKER.numerify("219########"),
                original.userStatus() == null || original.userStatus() == 1 ? 2 : 1);
    }
}
