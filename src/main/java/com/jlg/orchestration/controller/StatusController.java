package com.jlg.orchestration.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight liveness endpoint used by monitoring to confirm the service is up.
 */
@RestController
@RequestMapping("/api/status")
public class StatusController {

	/**
	 * @return a static {@code {"status": "OK"}} body with HTTP 200.
	 */
	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public @ResponseBody ResponseEntity<String> gatewayHome(){
		String body = "{\"status\": \"OK\"}";
		return new ResponseEntity<String>(body, HttpStatus.OK);
	}
}
