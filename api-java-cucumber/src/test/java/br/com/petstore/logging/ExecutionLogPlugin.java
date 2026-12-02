package br.com.petstore.logging;

import br.com.petstore.config.ConfigManager;
import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.HookTestStep;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Result;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCase;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestCaseStarted;
import io.cucumber.plugin.event.TestRunFinished;
import io.cucumber.plugin.event.TestRunStarted;
import io.cucumber.plugin.event.TestStep;
import io.cucumber.plugin.event.TestStepFinished;
import io.cucumber.plugin.event.TestStepStarted;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Plugin do Cucumber responsavel pelos logs de cada execucao:
 * <ul>
 *     <li>Inicio da execucao: ambiente, URL, tags filtradas e Java.</li>
 *     <li>Cenario: inicio (nome, tags e arquivo:linha), resultado e duracao.</li>
 *     <li>Passo: texto do Gherkin, resultado, duracao e motivo da falha.</li>
 *     <li>Fim da execucao: totais por status e a lista de cenarios que falharam com o motivo.</li>
 * </ul>
 * Tambem popula o MDC "cenario" (arquivo:linha), exibido em cada linha do log, o que permite
 * rastrear a execucao paralela e filtrar o log de um unico cenario.
 */
public class ExecutionLogPlugin implements ConcurrentEventListener {

    public static final String MDC_CENARIO = "cenario";

    private static final Logger LOG = LoggerFactory.getLogger("Execucao");
    private static final String LINHA = "=".repeat(100);
    private static final String LINHA_CENARIO = "-".repeat(100);

    private final Map<Status, AtomicInteger> totais = new ConcurrentHashMap<>();
    private final Queue<String> falhas = new ConcurrentLinkedQueue<>();
    private volatile Instant inicioExecucao = Instant.now();

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestRunStarted.class, this::inicioExecucao);
        publisher.registerHandlerFor(TestCaseStarted.class, this::inicioCenario);
        publisher.registerHandlerFor(TestStepStarted.class, this::inicioPasso);
        publisher.registerHandlerFor(TestStepFinished.class, this::fimPasso);
        publisher.registerHandlerFor(TestCaseFinished.class, this::fimCenario);
        publisher.registerHandlerFor(TestRunFinished.class, this::fimExecucao);
    }

    // ------------------------------------------------------------------
    // Execucao
    // ------------------------------------------------------------------

    private void inicioExecucao(TestRunStarted event) {
        inicioExecucao = event.getInstant();
        LOG.info(LINHA);
        LOG.info("EXECUCAO INICIADA");
        LOG.info("  Ambiente : {}", ConfigManager.env());
        LOG.info("  URL base : {}{}", ConfigManager.baseUrl(), ConfigManager.basePath());
        LOG.info("  Timeout  : {} ms", ConfigManager.timeoutMs());
        LOG.info("  Tags     : {}", System.getProperty("cucumber.filter.tags", "todas"));
        LOG.info("  Java     : {} | SO: {}", System.getProperty("java.version"), System.getProperty("os.name"));
        LOG.info(LINHA);
    }

    private void fimExecucao(TestRunFinished event) {
        long duracao = Duration.between(inicioExecucao, event.getInstant()).toMillis();
        int total = totais.values().stream().mapToInt(AtomicInteger::get).sum();

        LOG.info(LINHA);
        LOG.info("EXECUCAO FINALIZADA em {} ms | Cenarios: {} | Aprovados: {} | Reprovados: {} | Outros: {}",
                duracao, total, quantidade(Status.PASSED), quantidade(Status.FAILED),
                total - quantidade(Status.PASSED) - quantidade(Status.FAILED));

        if (!falhas.isEmpty()) {
            LOG.error("CENARIOS COM FALHA ({}):", falhas.size());
            falhas.forEach(falha -> LOG.error("  - {}", falha));
            LOG.error("Log individual de cada cenario: target/logs/cenarios/ | Log completo: target/logs/execucao.log");
        }
        if (event.getResult().getError() != null) {
            LOG.error("Erro fora dos cenarios (ex.: health check): {}", event.getResult().getError().getMessage());
        }
        LOG.info(LINHA);
    }

    // ------------------------------------------------------------------
    // Cenario
    // ------------------------------------------------------------------

    private void inicioCenario(TestCaseStarted event) {
        TestCase cenario = event.getTestCase();
        MDC.put(MDC_CENARIO, idCenario(cenario));
        LOG.info(LINHA_CENARIO);
        LOG.info("CENARIO INICIADO -> {}", cenario.getName());
        LOG.info("  Local: {} | Tags: {}", local(cenario), cenario.getTags());
    }

    private void fimCenario(TestCaseFinished event) {
        TestCase cenario = event.getTestCase();
        Result resultado = event.getResult();
        long duracao = resultado.getDuration().toMillis();
        totais.computeIfAbsent(resultado.getStatus(), s -> new AtomicInteger()).incrementAndGet();

        switch (resultado.getStatus()) {
            case PASSED -> LOG.info("CENARIO APROVADO -> {} ({} ms)", cenario.getName(), duracao);
            case FAILED -> {
                String motivo = motivo(resultado.getError());
                LOG.error("CENARIO REPROVADO -> {} ({} ms) | Motivo: {}", cenario.getName(), duracao, motivo);
                falhas.add(String.format("%s | %s | %s", local(cenario), cenario.getName(), emUmaLinha(motivo)));
            }
            default -> {
                LOG.warn("CENARIO {} -> {} ({} ms)", resultado.getStatus(), cenario.getName(), duracao);
                falhas.add(String.format("%s | %s | %s", local(cenario), cenario.getName(), resultado.getStatus()));
            }
        }
        // Descarta o que foi logado depois do anexo feito no hook @After
        ScenarioLogAppender.consumir(MDC.get(MDC_CENARIO));
        MDC.remove(MDC_CENARIO);
    }

    // ------------------------------------------------------------------
    // Passo
    // ------------------------------------------------------------------

    private void inicioPasso(TestStepStarted event) {
        if (event.getTestStep() instanceof PickleStepTestStep passo) {
            LOG.info("PASSO -> {}{} (linha {})", passo.getStep().getKeyword(), passo.getStep().getText(),
                    passo.getStep().getLine());
        }
    }

    private void fimPasso(TestStepFinished event) {
        TestStep passo = event.getTestStep();
        Result resultado = event.getResult();
        long duracao = resultado.getDuration().toMillis();
        boolean gherkin = passo instanceof PickleStepTestStep;
        String descricao = descricao(passo);

        switch (resultado.getStatus()) {
            case PASSED -> {
                if (gherkin) {
                    LOG.info("PASSO OK ({} ms)", duracao);
                }
            }
            case FAILED -> {
                LOG.error("PASSO FALHOU -> {} ({} ms)", descricao, duracao);
                LOG.error("  Motivo: {}", motivo(resultado.getError()));
                if (resultado.getError() != null) {
                    LOG.debug("  Stack trace:", resultado.getError());
                }
            }
            case SKIPPED -> {
                if (gherkin) {
                    LOG.warn("PASSO IGNORADO (passo anterior falhou) -> {}", descricao);
                }
            }
            case UNDEFINED -> LOG.error("PASSO SEM IMPLEMENTACAO -> {}", descricao);
            case AMBIGUOUS -> LOG.error("PASSO AMBIGUO (mais de um step definition) -> {} | {}", descricao,
                    motivo(resultado.getError()));
            default -> LOG.warn("PASSO {} -> {}", resultado.getStatus(), descricao);
        }
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    // Ex.: pet.feature:12 (unico por cenario, inclusive em Esquema do Cenario)
    public static String idCenario(TestCase cenario) {
        return arquivo(cenario) + ":" + cenario.getLocation().getLine();
    }

    private static String local(TestCase cenario) {
        return "features/" + idCenario(cenario);
    }

    private static String arquivo(TestCase cenario) {
        String uri = cenario.getUri().toString();
        return uri.substring(Math.max(uri.lastIndexOf('/'), uri.lastIndexOf(':')) + 1);
    }

    private static String descricao(TestStep passo) {
        if (passo instanceof PickleStepTestStep pickle) {
            return pickle.getStep().getKeyword() + pickle.getStep().getText();
        }
        if (passo instanceof HookTestStep hook) {
            return "Hook " + hook.getHookType() + " (" + hook.getCodeLocation() + ")";
        }
        return passo.getCodeLocation();
    }

    private static String motivo(Throwable erro) {
        if (erro == null) {
            return "nao informado";
        }
        String mensagem = erro.getMessage() == null ? "" : erro.getMessage().trim();
        return erro.getClass().getSimpleName() + (mensagem.isEmpty() ? "" : ": " + mensagem);
    }

    // Mensagem inteira em uma linha (ex.: "1 expectation failed. Expected status code <200> but was <500>.")
    private static String emUmaLinha(String texto) {
        String linha = texto.replaceAll("\\s*\\R\\s*", " ").trim();
        return linha.length() <= 400 ? linha : linha.substring(0, 400) + "...";
    }

    private int quantidade(Status status) {
        AtomicInteger valor = totais.get(status);
        return valor == null ? 0 : valor.get();
    }
}
