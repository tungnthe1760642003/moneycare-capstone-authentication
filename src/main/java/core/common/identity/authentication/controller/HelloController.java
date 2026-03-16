package core.common.identity.authentication.controller;

import core.common.identity.authentication.service.LoginServiceOther;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class HelloController {

	private final LoginServiceOther userService;
	@Value("${my.upload-size}")
	private String uploadSize;

    @GetMapping("/hello")
	@Operation(tags = "Hello Service", description = "When you send token information in the header it just says Hello")
	public ResponseEntity<String> sayHello() {

		String token = userService.login("duc", "123123");
		log.info("Token get from feign: {}", token);
		return ResponseEntity.ok(token);
	}

}
