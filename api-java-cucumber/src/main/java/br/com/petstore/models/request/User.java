package br.com.petstore.models.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Schema User.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record User(
        Long id,
        String username,
        String firstName,
        String lastName,
        String email,
        String password,
        String phone,
        Integer userStatus) {

    public User withFirstName(String newFirstName) {
        return new User(id, username, newFirstName, lastName, email, password, phone, userStatus);
    }

    public User withEmail(String newEmail) {
        return new User(id, username, firstName, lastName, newEmail, password, phone, userStatus);
    }
}
