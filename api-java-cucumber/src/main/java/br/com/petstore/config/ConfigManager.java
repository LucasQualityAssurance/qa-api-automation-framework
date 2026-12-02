package br.com.petstore.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centraliza a leitura das configuracoes do ambiente.
 * <p>
 * O ambiente e definido pela propriedade de sistema {@code env} (dev, hml, prod).
 * Qualquer chave do arquivo pode ser sobrescrita via linha de comando,
 * por exemplo: {@code mvn test -Dbase.url=http://outro-host:8080}.
 */
public final class ConfigManager {

    private static final Logger LOG = LoggerFactory.getLogger(ConfigManager.class);
    private static final String DEFAULT_ENV = "dev";
    private static final Properties PROPS = load();

    private ConfigManager() {
    }

    private static Properties load() {
        String env = System.getProperty("env", DEFAULT_ENV);
        String file = "environments/" + env + ".properties";
        Properties props = new Properties();

        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(file)) {
            if (in == null) {
                throw new IllegalStateException("Arquivo de ambiente nao encontrado: " + file);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler o arquivo de ambiente: " + file, e);
        }

        LOG.info("Ambiente carregado: [{}] -> {}{}", env,
                resolve(props, "base.url"), resolve(props, "base.path"));
        return props;
    }

    // Propriedade de sistema tem prioridade sobre o arquivo
    private static String resolve(Properties props, String key) {
        return System.getProperty(key, props.getProperty(key));
    }

    private static String get(String key) {
        String value = resolve(PROPS, key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Configuracao obrigatoria ausente: " + key);
        }
        return value.trim();
    }

    public static String env() {
        return System.getProperty("env", DEFAULT_ENV);
    }

    public static String baseUrl() {
        return get("base.url");
    }

    public static String basePath() {
        return get("base.path");
    }

    public static int timeoutMs() {
        return Integer.parseInt(get("timeout.ms"));
    }
}
