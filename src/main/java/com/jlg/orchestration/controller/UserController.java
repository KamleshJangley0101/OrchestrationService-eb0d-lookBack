package com.jlg.orchestration.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.jlg.orchestration.service.UserService;

@RestController
@RequestMapping("/api/v1/identity/users")
public class UserController implements UserApi {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@Override
	@DeleteMapping("/{targetUserLoginId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteUser(
			@PathVariable String targetUserLoginId,
			@RequestHeader("X-Customer-Number") String customerNumber) {
		userService.deleteUser(targetUserLoginId, customerNumber);
	}
}

