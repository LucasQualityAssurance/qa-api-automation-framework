package br.com.petstore.hooks;

import br.com.petstore.context.ScenarioContext;
import br.com.petstore.logging.ExecutionLogPlugin;
import br.com.petstore.logging.ScenarioLogAppender;
import br.com.petstore.support.AllureEnvironment;
import br.com.petstore.support.ApiHealthCheck;
import br.com.petstore.support.LogUtils;
import io.cucumber.java.After;
import io.cucumber.java.BeforeAll;
import io.cucumber.java.Scenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Hooks globais da execucao.
 * <ul>
 *     <li>@BeforeAll: metadados do Allure e health check da API (uma vez por execucao).</li>
 *     <li>@After: diagnostico em caso de falha, limpeza da massa e anexo do log do cenario.</li>
 * </ul>
 */
public class Hooks {

    private static final Logger LOG = LoggerFactory.getLogger("Hooks");
    private static final Path DIR_LOGS_CENARIOS =
            Path.of(System.getProperty("logs.directory", "target/logs"), "cenarios");

    private final ScenarioContext ctx;

    public Hooks(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @BeforeAll
    public static void prepararExecucao() {
        AllureEnvironment.gerar();
        ApiHealthCheck.verificar();
    }

    // Um unico @After garante a ordem: diagnostico -> limpeza -> anexo do log (que inclui a limpeza)
    @After
    public void finalizarCenario(Scenario scenario) {
        if (scenario.isFailed()) {
            String diagnostico = ctx.diagnostico();
            LOG.error("DIAGNOSTICO DA FALHA:\n{}", diagnostico);
            scenario.attach(diagnostico, "text/plain", "Diagnostico da falha");
        }

        ctx.limparMassa();

        String id = MDC.get(ExecutionLogPlugin.MDC_CENARIO);
        String log = ScenarioLogAppender.consumir(id);
        if (!log.isBlank()) {
            scenario.attach(log, "text/plain", "Log do cenario");
            salvarLog(id, scenario, log);
        }
    }

    // target/logs/cenarios/FAILED_pet.feature-12_Consultar_pet_por_ID.log
    private void salvarLog(String id, Scenario scenario, String log) {
        String nome = scenario.getStatus() + "_" + LogUtils.nomeArquivo(id.replace(':', '-') + "_" + scenario.getName());
        try {
            Files.createDirectories(DIR_LOGS_CENARIOS);
            Files.writeString(DIR_LOGS_CENARIOS.resolve(nome + ".log"), log, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Nao foi possivel gravar o log do cenario: {}", e.getMessage());
        }
    }
}
