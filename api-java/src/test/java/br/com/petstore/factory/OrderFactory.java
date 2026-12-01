package br.com.petstore.factory;

import br.com.petstore.models.enums.OrderStatus;
import br.com.petstore.models.request.Order;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Massa de dados para o recurso Order.
 */
public final class OrderFactory {

    // Mesmo formato devolvido pela API: 2026-12-01T10:00:00.000+00:00
    private static final DateTimeFormatter API_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx");

    private OrderFactory() {
    }

    public static Order pedidoValido(long petId) {
        return pedidoComStatus(petId, OrderStatus.PLACED);
    }

    public static Order pedidoComStatus(long petId, OrderStatus status) {
        return new Order(
                IdGenerator.novoId(),
                petId,
                ThreadLocalRandom.current().nextInt(1, 10),
                dataEnvio(),
                status,
                false);
    }

    private static String dataEnvio() {
        return OffsetDateTime.now(ZoneOffset.UTC)
                .plusDays(3)
                .truncatedTo(ChronoUnit.SECONDS)
                .format(API_DATE);
    }
}
