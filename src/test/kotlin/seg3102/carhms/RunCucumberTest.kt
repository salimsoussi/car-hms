package seg3102.carhms

import io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME
import io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.IncludeEngines
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

/** Exécute tous les contrats Cucumber avec ./gradlew test. */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("seg3102/carhms/contracts")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "seg3102.carhms.steps")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, html:build/reports/cucumber/contrats.html")
class RunCucumberTest
