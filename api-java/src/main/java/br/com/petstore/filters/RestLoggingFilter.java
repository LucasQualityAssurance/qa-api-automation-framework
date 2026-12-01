package br.com.petstore.filters;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.http.Header;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Filtro do REST Assured que registra request e response via SLF4J.
 * <p>
 * - Mascara dados sensiveis (password e api_key) antes de gravar no log.
 * - Trunca corpos muito grandes para nao poluir o arquivo de log.
 */
public class RestLoggingFilter implements Filter {

    private static final Logger LOG = LoggerFactory.getLogger(RestLoggingFilter.class);
    private static final int MAX_BODY_LENGTH = 2_000;
    private static final String MASK = "*****";
    private static final Set<String> SENSITIVE_HEADERS = Set.of("api_key", "authorization");

    // Mascara "password":"valor" no JSON e password=valor em query string / form
    private static final Pattern JSON_PASSWORD = Pattern.compile("(\"password\"\\s*:\\s*\")[^\"]*(\")");
    private static final Pattern QUERY_PASSWORD = Pattern.compile("(password=)[^&\\s]*");

    @Override
    public Response filter(FilterableRequestSpecification request,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {

        LOG.info(">>> {} {}", request.getMethod(), mask(request.getURI()));
        if (LOG.isDebugEnabled()) {
            LOG.debug(">>> Headers: {}", formatHeaders(request));
        }
        Object body = request.getBody();
        if (body != null) {
            LOG.info(">>> Body: {}", truncate(mask(String.valueOf(body))));
        }

        long start = System.currentTimeMillis();
        Response response = ctx.next(request, responseSpec);
        long elapsed = System.currentTimeMillis() - start;

        String responseBody = response.getBody() == null ? "" : response.getBody().asString();
        LOG.info("<<< Status: {} | Tempo: {} ms", response.getStatusCode(), elapsed);
        if (!responseBody.isBlank()) {
            LOG.info("<<< Body: {}", truncate(mask(responseBody)));
        }
        if (response.getStatusCode() >= 500) {
            LOG.warn("<<< Erro no servidor ({}) em {} {}", response.getStatusCode(),
                    request.getMethod(), request.getURI());
        }
        return response;
    }

    private String formatHeaders(FilterableRequestSpecification request) {
        return request.getHeaders().asList().stream()
                .map(this::maskHeader)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private String maskHeader(Header header) {
        boolean sensitive = SENSITIVE_HEADERS.contains(header.getName().toLowerCase());
        return header.getName() + "=" + (sensitive ? MASK : header.getValue());
    }

    private static String mask(String text) {
        String masked = JSON_PASSWORD.matcher(text).replaceAll("$1" + MASK + "$2");
        return QUERY_PASSWORD.matcher(masked).replaceAll("$1" + MASK);
    }

    private static String truncate(String text) {
        String singleLine = text.replaceAll("\\s*\\R\\s*", " ");
        return singleLine.length() <= MAX_BODY_LENGTH
                ? singleLine
                : singleLine.substring(0, MAX_BODY_LENGTH) + "... (truncado)";
    }
}
