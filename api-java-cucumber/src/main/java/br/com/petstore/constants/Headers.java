package br.com.petstore.constants;

/**
 * Headers definidos no contrato da API.
 */
public final class Headers {

    private Headers() {
    }

    // Retornados pelo GET /user/login
    public static final String X_RATE_LIMIT = "X-Rate-Limit";
    public static final String X_EXPIRES_AFTER = "X-Expires-After";

    // Esquema de seguranca "api_key" (header)
    public static final String API_KEY = "api_key";
}
