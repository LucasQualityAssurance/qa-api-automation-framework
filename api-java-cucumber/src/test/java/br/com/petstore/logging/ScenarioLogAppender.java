package br.com.petstore.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.Layout;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Appender do Logback que guarda em memoria as linhas de log de cada cenario,
 * separadas pelo MDC "cenario". Ao final do cenario o conteudo e anexado ao
 * relatorio (Allure e HTML do Cucumber) e gravado em target/logs/cenarios/.
 * <p>
 * Assim cada cenario tem o proprio log isolado, mesmo na execucao paralela.
 */
public class ScenarioLogAppender extends AppenderBase<ILoggingEvent> {

    private static final Map<String, StringBuffer> BUFFERS = new ConcurrentHashMap<>();

    private Layout<ILoggingEvent> layout;

    public void setLayout(Layout<ILoggingEvent> layout) {
        this.layout = layout;
    }

    @Override
    protected void append(ILoggingEvent event) {
        String cenario = event.getMDCPropertyMap().get(ExecutionLogPlugin.MDC_CENARIO);
        if (cenario == null || layout == null) {
            return;
        }
        BUFFERS.computeIfAbsent(cenario, k -> new StringBuffer()).append(layout.doLayout(event));
    }

    // Retorna e remove o log acumulado do cenario
    public static String consumir(String cenario) {
        if (cenario == null) {
            return "";
        }
        StringBuffer buffer = BUFFERS.remove(cenario);
        return buffer == null ? "" : buffer.toString();
    }
}
