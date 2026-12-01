package br.com.petstore.extensions;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.Optional;

/**
 * Extensao JUnit 5 responsavel pelos logs de ciclo de vida dos testes:
 * inicio, fim, duracao e resultado (sucesso, falha, abortado ou desabilitado).
 * Tambem popula o MDC "teste", exibido em cada linha do log.
 */
public class TestLoggerExtension implements BeforeAllCallback, BeforeEachCallback, AfterEachCallback, TestWatcher {

    private static final Logger LOG = LoggerFactory.getLogger("Execucao");
    private static final String MDC_KEY = "teste";
    private static final String START_TIME = "inicio";
    private static final String LINE = "=".repeat(90);

    @Override
    public void beforeAll(ExtensionContext context) {
        LOG.info(LINE);
        LOG.info("SUITE: {}", context.getDisplayName());
        LOG.info(LINE);
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        MDC.put(MDC_KEY, context.getRequiredTestMethod().getName());
        store(context).put(START_TIME, System.currentTimeMillis());
        LOG.info("INICIO  -> {}", context.getDisplayName());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        // O MDC e limpo no TestWatcher, depois que o resultado foi registrado
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        LOG.info("SUCESSO -> {} ({} ms)", context.getDisplayName(), duration(context));
        MDC.remove(MDC_KEY);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        LOG.error("FALHA   -> {} ({} ms) | Motivo: {}", context.getDisplayName(), duration(context),
                cause.getMessage());
        MDC.remove(MDC_KEY);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        LOG.warn("ABORTADO -> {} | Motivo: {}", context.getDisplayName(), cause.getMessage());
        MDC.remove(MDC_KEY);
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        LOG.warn("DESABILITADO -> {} | Motivo: {}", context.getDisplayName(), reason.orElse("nao informado"));
    }

    private long duration(ExtensionContext context) {
        Long start = store(context).get(START_TIME, Long.class);
        return start == null ? 0 : System.currentTimeMillis() - start;
    }

    private ExtensionContext.Store store(ExtensionContext context) {
        return context.getStore(ExtensionContext.Namespace.create(getClass(), context.getUniqueId()));
    }
}
