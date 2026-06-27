package com.dustailabs.relay.llm;

public class ClaudeOutputException extends RuntimeException {
	public ClaudeOutputException(String message) {
		super(message);
	}

	public ClaudeOutputException(String message, Throwable cause) {
		super(message, cause);
	}
}
