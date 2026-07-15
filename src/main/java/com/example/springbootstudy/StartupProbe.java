package com.example.springbootstudy;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.stereotype.Component;

/**
 * 容器刷新完成后输出一份精简快照。Environment 可能包含密钥，因此不遍历输出任意配置值。
 */
@Component
public final class StartupProbe implements ApplicationRunner {

	private static final String STUDY_MESSAGE = "study.message";
	private final ConfigurableEnvironment environment;
	private final StudyProperties properties;
	private final AtomicInteger runCount = new AtomicInteger();

	public StartupProbe(ConfigurableEnvironment environment, StudyProperties properties) {
		this.environment = environment;
		this.properties = properties;
	}

	@Override
	public void run(ApplicationArguments args) {
		runCount.incrementAndGet();
		System.out.println("\n=== Startup probe ===");
		System.out.printf("active profiles         : %s%n", Arrays.toString(environment.getActiveProfiles()));
		System.out.printf("Environment value       : %s%n", environment.getProperty(STUDY_MESSAGE));
		System.out.printf("@ConfigurationProperties: %s%n", properties);
		System.out.printf("option names            : %s%n", args.getOptionNames());
		System.out.println("PropertySources (high priority first):");

		int index = 0;
		for (PropertySource<?> propertySource : environment.getPropertySources()) {
			Object studyMessage = propertySource.containsProperty(STUDY_MESSAGE)
					? propertySource.getProperty(STUDY_MESSAGE) : "-";
			System.out.printf("  %02d %-45s %-35s study.message=%s%n", index++, propertySource.getName(),
					propertySource.getClass().getSimpleName(), studyMessage);
		}
		System.out.println("=====================\n");
	}

	public int getRunCount() {
		return runCount.get();
	}

}
