package com.dustailabs.relay.web;

import com.dustailabs.relay.pipeline.ReplayLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;

@RestController
@RequestMapping("/api/replay")
public class ReplayController {

	private final ReplayLogService replayLogService;

	public ReplayController(ReplayLogService replayLogService) {
		this.replayLogService = replayLogService;
	}

	@GetMapping
	public Collection<ReplayLogService.ReplayEntry> list() {
		return replayLogService.list();
	}

	@GetMapping("/{eventId}")
	public ResponseEntity<ReplayLogService.ReplayEntry> get(@PathVariable String eventId) {
		return replayLogService.get(eventId)
				.map(ResponseEntity::ok)
				.orElseGet(() -> ResponseEntity.notFound().build());
	}

	@PostMapping("/{eventId}")
	public ResponseEntity<Void> replay(@PathVariable String eventId) {
		boolean replayed = replayLogService.replay(eventId);
		return replayed ? ResponseEntity.accepted().build() : ResponseEntity.notFound().build();
	}
}
