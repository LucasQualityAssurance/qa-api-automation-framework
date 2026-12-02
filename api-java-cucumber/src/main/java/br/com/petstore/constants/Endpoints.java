package br.com.petstore.constants;

/**
 * Rotas da API Petstore (OpenAPI 3.0 - /api/v3).
 * Mapeadas a partir do openapi.yaml do repositorio swagger-api/swagger-petstore.
 */
public final class Endpoints {

    private Endpoints() {
    }

    // ---------- Pet ----------
    public static final String PET = "/pet";
    public static final String PET_BY_ID = "/pet/{petId}";
    public static final String PET_FIND_BY_STATUS = "/pet/findByStatus";
    public static final String PET_FIND_BY_TAGS = "/pet/findByTags";
    public static final String PET_UPLOAD_IMAGE = "/pet/{petId}/uploadImage";

    // ---------- Store ----------
    public static final String STORE_INVENTORY = "/store/inventory";
    public static final String STORE_ORDER = "/store/order";
    public static final String STORE_ORDER_BY_ID = "/store/order/{orderId}";

    // ---------- User ----------
    public static final String USER = "/user";
    public static final String USER_CREATE_WITH_LIST = "/user/createWithList";
    public static final String USER_LOGIN = "/user/login";
    public static final String USER_LOGOUT = "/user/logout";
    public static final String USER_BY_USERNAME = "/user/{username}";

    // ---------- Path params ----------
    public static final String PARAM_PET_ID = "petId";
    public static final String PARAM_ORDER_ID = "orderId";
    public static final String PARAM_USERNAME = "username";
}
