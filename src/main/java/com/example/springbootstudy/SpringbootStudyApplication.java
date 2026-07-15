package com.example.springbootstudy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(StudyProperties.class)
public class SpringbootStudyApplication {

	public static void main(String[] args) {
		SpringApplication application = createApplication();
		application.addListeners(new StartupLifecycleListener());
		application.run(args);
	}

	/**
	 * 显式构造应用，方便从用户代码直接单步进入
	 * {@link SpringApplication#run(String...)}。
	 */
	public static SpringApplication createApplication() {
		SpringApplication application = new SpringApplication(SpringbootStudyApplication.class);
		application.setWebApplicationType(WebApplicationType.NONE);
		return application;
	}

}
