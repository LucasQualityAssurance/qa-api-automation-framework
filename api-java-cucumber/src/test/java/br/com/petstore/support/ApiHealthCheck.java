package br.com.petstore.support;

import br.com.petstore.config.ConfigManager;
import br.com.petstore.constants.Endpoints;
import br.com.petstore.constants.Headers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Verifica, uma unica vez por execucao, se a API esta acessivel e respondendo.
 * <ul>
 *     <li>Sem conexao: interrompe a execucao com uma mensagem clara, em vez de gerar
 *     dezenas de erros "Connection refused".</li>
 *     <li>Com conexao, mas respondendo 5xx: segue a execucao e registra um alerta no log,
 *     indicando que as falhas seguintes provavelmente sao do ambiente e nao dos testes.</li>
 * </ul>
 */
public final class ApiHealthCheck {

    private static final Logger LOG = LoggerFactory.getLogger("HealthCheck");
    private static final int TIMEOUT_MS = 5_000;

    private ApiHealthCheck() {
    }

    public static void verificar() {
        URI uri = URI.create(ConfigManager.baseUrl());
        int porta = uri.getPort() != -1 ? uri.getPort() : ("https".equals(uri.getScheme()) ? 443 : 80);

        if (!conecta(uri.getHost(), porta)) {
            throw new IllegalStateException(String.format(
                    "API indisponivel em %s (ambiente '%s'). Suba o Petstore localmente "
                            + "(veja o README, secao 'Pre-requisitos') ou informe outro ambiente com -Denv=<ambiente>.",
                    ConfigManager.baseUrl(), ConfigManager.env()));
        }
        verificarResposta();
    }

    private static boolean conecta(String host, int porta) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, porta), TIMEOUT_MS);
            LOG.info("API acessivel em {}:{}", host, porta);
            return true;
        } catch (Exception e) {
            LOG.error("API inacessivel em {}:{} -> {}", host, porta, e.getMessage());
            return false;
        }
    }

    // Sonda um endpoint funcional (usa a base de dados da API) para detectar ambiente degradado
    private static void verificarResposta() {
        String url = ConfigManager.baseUrl() + ConfigManager.basePath() + Endpoints.STORE_INVENTORY;
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(TIMEOUT_MS)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(TIMEOUT_MS))
                    .header(Headers.API_KEY, "special-key")
                    .GET()
                    .build();
            long inicio = System.currentTimeMillis();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            long tempo = System.currentTimeMillis() - inicio;

            if (response.statusCode() >= 500) {
                LOG.error("API DEGRADADA: GET {} respondeu HTTP {} em {} ms | corpo: {}", url,
                        response.statusCode(), tempo, LogUtils.resumir(response.body()));
                LOG.error("As falhas com status 5xx nesta execucao provavelmente sao do ambiente, nao dos testes.");
            } else {
                LOG.info("API respondendo: GET {} -> HTTP {} em {} ms", url, response.statusCode(), tempo);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOG.warn("Nao foi possivel sondar {}: {}", url, e.getMessage());
        }
    }
}
