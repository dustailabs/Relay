package com.dustailabs.relay.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(RelayProperties.class)
public class AppConfig {

	// Intentionally no custom ObjectMapper @Bean here: Spring Boot's
	// auto-configured one (via spring-boot-starter-web's spring-boot-starter-json)
	// already registers JavaTimeModule, which ReplayLogService.ReplayEntry's
	// java.time.Instant field needs for JSON serialization. Defining our own
	// plain `new ObjectMapper()` here would silently override that and break
	// it at runtime on GET /api/replay.

	@Bean
	public RestClient anthropicRestClient(RelayProperties properties) {
		return RestClient.builder()
				.baseUrl(properties.getAnthropic().getBaseUrl())
				.defaultHeader("x-api-key", properties.getAnthropic().getApiKey())
				.defaultHeader("anthropic-version", properties.getAnthropic().getAnthropicVersion())
				.defaultHeader("content-type", "application/json")
				.build();
	}
}
