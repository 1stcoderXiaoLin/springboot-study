package com.example.springbootstudy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

@ExtendWith(OutputCaptureExtension.class)
class StartupFlowIntegrationTests {

	@Test
	void startsAsNonWebApplicationRunsRunnerAndPublishesLifecycleEvents() {
		StartupLifecycleListener listener = new StartupLifecycleListener();
		SpringApplication application = testApplication(listener);

		ConfigurableApplicationContext context = application.run();
		assertThat(context).isInstanceOf(AnnotationConfigApplicationContext.class);
		assertThat(context.getBean(StartupProbe.class).getRunCount()).isEqualTo(1);
		context.close();

		assertThat(listener.getRecordedEvents()).containsSubsequence(
				"ApplicationStartingEvent",
				"ApplicationEnvironmentPreparedEvent",
				"ApplicationContextInitializedEvent",
				"ApplicationPreparedEvent",
				"ApplicationStartedEvent",
				"ApplicationReadyEvent",
				"ContextClosedEvent");
	}

	@Test
	void bindsDefaultYamlToTypedProperties() {
		try (ConfigurableApplicationContext context = testApplication().run()) {
			StudyProperties properties = context.getBean(StudyProperties.class);
			assertThat(properties.message()).isEqualTo("from-application-yaml");
			assertThat(properties.timeout()).hasSeconds(2);
			assertThat(properties.feature().enabled()).isFalse();
		}
	}

	@Test
	void profileSpecificYamlOverridesDefaultYaml() {
		try (ConfigurableApplicationContext context = testApplication()
				.run("--spring.profiles.active=local")) {
			StudyProperties properties = context.getBean(StudyProperties.class);
			assertThat(properties.message()).isEqualTo("from-application-local-yaml");
			assertThat(properties.feature().enabled()).isTrue();
			assertThat(properties.feature().mode()).isEqualTo("local");
		}
	}

	@Test
	void commandLinePropertyOverridesYamlForEnvironmentAndBinding() {
		try (ConfigurableApplicationContext context = testApplication()
				.run("--study.message=from-command-line")) {
			assertThat(context.getEnvironment().getProperty("study.message"))
					.isEqualTo("from-command-line");
			assertThat(context.getBean(StudyProperties.class).message())
					.isEqualTo("from-command-line");
		}
	}

	@Test
	void debugFlagPrintsConditionEvaluationReport(CapturedOutput output) {
		try (ConfigurableApplicationContext ignored = testApplication().run("--debug")) {
			assertThat(output).contains("CONDITIONS EVALUATION REPORT");
		}
	}

	private SpringApplication testApplication(StartupLifecycleListener... listeners) {
		SpringApplication application = SpringbootStudyApplication.createApplication();
		application.setRegisterShutdownHook(false);
		application.setLogStartupInfo(false);
		application.addListeners(listeners);
		return application;
	}

}
