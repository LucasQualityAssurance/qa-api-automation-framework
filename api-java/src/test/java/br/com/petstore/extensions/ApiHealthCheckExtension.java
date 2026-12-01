package br.com.petstore.extensions;

import br.com.petstore.config.ConfigManager;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;

/**
 * Verifica, uma unica vez por execucao, se a API esta acessivel.
 * Se nao estiver, interrompe as suites com uma mensagem clara
 * em vez de gerar dezenas de erros "Connection refused".
 */
public class ApiHealthCheckExtension implements BeforeAllCallback {

    private static final Logger LOG = LoggerFactory.getLogger("HealthCheck");
    private static final int TIMEOUT_MS = 5_000;

    // Resultado compartilhado entre todas as classes de teste
    private static volatile Boolean disponivel;

    @Override
    public void beforeAll(ExtensionContext context) {
        if (disponivel == null) {
            synchronized (ApiHealthCheckExtension.class) {
                if (disponivel == null) {
                    disponivel = verificar();
                }
            }
        }
        if (!disponivel) {
            throw new IllegalStateException(String.format(
                    "API indisponivel em %s (ambiente '%s'). Suba o Petstore localmente "
                            + "(veja o README, secao 'Pre-requisitos') ou informe outro ambiente com -Denv=<ambiente>.",
                    ConfigManager.baseUrl(), ConfigManager.env()));
        }
    }

    private static boolean verificar() {
        URI uri = URI.create(ConfigManager.baseUrl());
        int porta = uri.getPort() != -1 ? uri.getPort() : ("https".equals(uri.getScheme()) ? 443 : 80);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(uri.getHost(), porta), TIMEOUT_MS);
            LOG.info("API acessivel em {}:{}", uri.getHost(), porta);
            return true;
        } catch (Exception e) {
            LOG.error("API inacessivel em {}:{} -> {}", uri.getHost(), porta, e.getMessage());
            return false;
        }
    }
}
