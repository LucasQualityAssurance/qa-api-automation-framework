package br.com.petstore.factory;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Gera IDs unicos para a massa de teste.
 * A faixa alta evita colisao com os registros pre-carregados do Petstore
 * (pets 1-10, pedidos 1-10, usuarios user1..user10).
 */
public final class IdGenerator {

    private static final long MIN = 100_000_000L;
    private static final long MAX = 9_000_000_000L;

    private IdGenerator() {
    }

    public static long novoId() {
        return ThreadLocalRandom.current().nextLong(MIN, MAX);
    }

    // ID que com seguranca nao existe na base (usado em cenarios negativos)
    public static long idInexistente() {
        return ThreadLocalRandom.current().nextLong(MAX, Long.MAX_VALUE / 2);
    }
}
