package br.com.petstore.models.request;

import br.com.petstore.models.enums.OrderStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Schema Order. O shipDate trafega como string ISO-8601 (date-time).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record Order(
        Long id,
        Long petId,
        Integer quantity,
        String shipDate,
        OrderStatus status,
        Boolean complete) {
}
