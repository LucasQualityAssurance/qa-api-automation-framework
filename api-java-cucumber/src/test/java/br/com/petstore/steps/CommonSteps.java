package br.com.petstore.steps;

import br.com.petstore.context.ScenarioContext;
import br.com.petstore.specs.ResponseSpecs;
import io.cucumber.java.pt.Entao;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Validacoes genericas da ultima resposta, reutilizadas por todas as features.
 */
public class CommonSteps {

    private static final Logger LOG = LoggerFactory.getLogger(CommonSteps.class);
    private static final String DIR_SCHEMAS = "schemas/";

    private final ScenarioContext ctx;

    public CommonSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    // Valida o status HTTP e o SLA de tempo de resposta (timeout.ms do ambiente)
    @Entao("o status da resposta deve ser {int}")
    public void oStatusDaRespostaDeveSer(int status) {
        ctx.validar(ctx.requisicao(), ctx.resposta(), ResponseSpecs.status(status), status);
        LOG.info("Status HTTP {} confirmado em {} ms", status, ctx.resposta().time());
    }

    @Entao("a resposta deve estar no formato JSON")
    public void aRespostaDeveEstarNoFormatoJson() {
        String contentType = ctx.resposta().contentType();
        LOG.info("Content-Type recebido: {}", contentType);
        assertThat(contentType).as("Content-Type").contains("application/json");
    }

    @Entao("a resposta deve respeitar o contrato {string}")
    public void aRespostaDeveRespeitarOContrato(String schema) {
        LOG.info("Validando contrato com o JSON Schema {}", schema);
        try {
            ctx.resposta().then().body(matchesJsonSchemaInClasspath(DIR_SCHEMAS + schema));
        } catch (AssertionError e) {
            throw new AssertionError("Quebra de contrato (JSON Schema " + schema + ") em "
                    + ctx.requisicao() + " -> " + e.getMessage().trim(), e);
        }
    }

    @Entao("o corpo da resposta deve conter {string}")
    public void oCorpoDaRespostaDeveConter(String texto) {
        Response resposta = ctx.resposta();
        assertThat(resposta.asString()).as("corpo da resposta de " + ctx.requisicao()).contains(texto);
    }
}
