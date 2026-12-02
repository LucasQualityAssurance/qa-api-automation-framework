package br.com.petstore.support;

/**
 * Utilitarios de formatacao para o log.
 */
public final class LogUtils {

    private static final int MAX_LENGTH = 1_000;

    private LogUtils() {
    }

    // Uma linha so e com tamanho limitado, para nao poluir o arquivo de log
    public static String resumir(String texto) {
        if (texto == null || texto.isBlank()) {
            return "(vazio)";
        }
        String linha = texto.replaceAll("\\s*\\R\\s*", " ").trim();
        return linha.length() <= MAX_LENGTH ? linha : linha.substring(0, MAX_LENGTH) + "... (truncado)";
    }

    // Nome seguro para arquivo
    public static String nomeArquivo(String texto) {
        String normalizado = texto.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("_+", "_");
        return normalizado.length() <= 80 ? normalizado : normalizado.substring(0, 80);
    }
}
