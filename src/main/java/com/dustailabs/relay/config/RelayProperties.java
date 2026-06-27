package com.dustailabs.relay.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "relay")
public class RelayProperties {

	private Topics topics = new Topics();
	private Anthropic anthropic = new Anthropic();
	private Classification classification = new Classification();

	public Topics getTopics() {
		return topics;
	}

	public void setTopics(Topics topics) {
		this.topics = topics;
	}

	public Anthropic getAnthropic() {
		return anthropic;
	}

	public void setAnthropic(Anthropic anthropic) {
		this.anthropic = anthropic;
	}

	public Classification getClassification() {
		return classification;
	}

	public void setClassification(Classification classification) {
		this.classification = classification;
	}

	public static class Topics {
		private String incoming = "incoming-events";
		private String actions = "actions";
		private String deadLetter = "dead-letter-events";

		public String getIncoming() {
			return incoming;
		}

		public void setIncoming(String incoming) {
			this.incoming = incoming;
		}

		public String getActions() {
			return actions;
		}

		public void setActions(String actions) {
			this.actions = actions;
		}

		public String getDeadLetter() {
			return deadLetter;
		}

		public void setDeadLetter(String deadLetter) {
			this.deadLetter = deadLetter;
		}
	}

	public static class Anthropic {
		private String apiKey = "";
		private String baseUrl = "https://api.anthropic.com";
		private String model = "claude-sonnet-4-6";
		private String anthropicVersion = "2023-06-01";
		private int maxTokens = 1024;

		public String getApiKey() {
			return apiKey;
		}

		public void setApiKey(String apiKey) {
			this.apiKey = apiKey;
		}

		public String getBaseUrl() {
			return baseUrl;
		}

		public void setBaseUrl(String baseUrl) {
			this.baseUrl = baseUrl;
		}

		public String getModel() {
			return model;
		}

		public void setModel(String model) {
			this.model = model;
		}

		public String getAnthropicVersion() {
			return anthropicVersion;
		}

		public void setAnthropicVersion(String anthropicVersion) {
			this.anthropicVersion = anthropicVersion;
		}

		public int getMaxTokens() {
			return maxTokens;
		}

		public void setMaxTokens(int maxTokens) {
			this.maxTokens = maxTokens;
		}
	}

	public static class Classification {
		private int maxRetries = 2;

		public int getMaxRetries() {
			return maxRetries;
		}

		public void setMaxRetries(int maxRetries) {
			this.maxRetries = maxRetries;
		}
	}
}
