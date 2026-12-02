package br.com.petstore.runners;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

/**
 * Ponto de entrada da execucao pelo Maven (Surefire) e pela IDE.
 * <p>
 * Executa todas as features de src/test/resources/features. Glue, plugins,
 * paralelismo e recursos exclusivos ficam em junit-platform.properties.
 * Filtro por tag: {@code mvn test -Dcucumber.filter.tags="@smoke"}.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
public class CucumberRunnerTest {
}
