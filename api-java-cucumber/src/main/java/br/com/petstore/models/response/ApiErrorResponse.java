package br.com.petstore.models.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resposta de erro padrao da API (schema ApiResponse: code, type, message).
 * Retornada, por exemplo, em erros de validacao de entrada (HTTP 400).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiErrorResponse(Integer code, String type, String message) {
}
