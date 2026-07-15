package com.example.springbootstudy;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Environment 中同一组配置的类型安全视图。
 */
@ConfigurationProperties(prefix = "study")
public record StudyProperties(String message, Duration timeout, Feature feature) {

	public record Feature(boolean enabled, String mode) {
	}

}
