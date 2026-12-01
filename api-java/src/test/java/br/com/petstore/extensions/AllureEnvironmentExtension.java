package br.com.petstore.extensions;

import br.com.petstore.config.ConfigManager;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Prepara os metadados do relatorio Allure, uma unica vez por execucao:
 * <ul>
 *     <li>environment.properties: aba "Environment" (ambiente, URL, Java, SO)</li>
 *     <li>categories.json: aba "Categories" (classificacao das falhas por tipo)</li>
 * </ul>
 */
public class AllureEnvironmentExtension implements BeforeAllCallback {

    private static final Logger LOG = LoggerFactory.getLogger("Allure");
    private static final AtomicBoolean GERADO = new AtomicBoolean(false);
    private static final String CATEGORIES = "allure/categories.json";

    @Override
    public void beforeAll(ExtensionContext context) {
        if (!GERADO.compareAndSet(false, true)) {
            return;
        }
        Path resultados = Path.of(System.getProperty("allure.results.directory", "target/allure-results"));
        try {
            Files.createDirectories(resultados);
            escreverAmbiente(resultados.resolve("environment.properties"));
            copiarCategorias(resultados.resolve("categories.json"));
            LOG.info("Metadados do Allure gerados em {}", resultados.toAbsolutePath());
        } catch (IOException e) {
            // Falha nos metadados nao deve impedir a execucao dos testes
            LOG.warn("Nao foi possivel gerar os metadados do Allure: {}", e.getMessage());
        }
    }

    private void escreverAmbiente(Path destino) throws IOException {
        Properties props = new Properties();
        props.setProperty("Ambiente", ConfigManager.env());
        props.setProperty("Base.URL", ConfigManager.baseUrl() + ConfigManager.basePath());
        props.setProperty("Timeout.ms", String.valueOf(ConfigManager.timeoutMs()));
        props.setProperty("Java", System.getProperty("java.version"));
        props.setProperty("Sistema.Operacional", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        try (OutputStream out = Files.newOutputStream(destino)) {
            props.store(out, "Gerado automaticamente pela suite de testes");
        }
    }

    private void copiarCategorias(Path destino) throws IOException {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(CATEGORIES)) {
            if (in == null) {
                LOG.warn("Arquivo {} nao encontrado no classpath", CATEGORIES);
                return;
            }
            Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
