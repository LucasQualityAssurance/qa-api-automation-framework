package br.com.petstore.constants;

/**
 * Mensagens retornadas pela API, extraidas dos controllers do Petstore
 * (PetController, OrderController e UserController).
 */
public final class Messages {

    private Messages() {
    }

    public static final String PET_NOT_FOUND = "Pet not found";
    public static final String PET_DELETED = "Pet deleted";
    public static final String ORDER_NOT_FOUND = "Order not found";
    public static final String USER_NOT_FOUND = "User not found";
    public static final String USER_LOGGED_IN = "Logged in user session:";
    public static final String USER_LOGGED_OUT = "User logged out";
    public static final String INPUT_ERROR = "Input error";
}
