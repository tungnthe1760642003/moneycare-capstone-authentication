package core.common.identity.authentication.exceptions;

import core.common.identity.authentication.controller.HelloController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@RestControllerAdvice(basePackageClasses = HelloController.class)
public class HelloControllerAdvice {

	@ExceptionHandler(BadCredentialsException.class)
	ResponseEntity<ApiExceptionResponse> handleRegistrationException(BadCredentialsException exception) {
		// Translate "Bad credentials" to Vietnamese
		String message = "Tên đăng nhập hoặc mật khẩu không chính xác";
		final ApiExceptionResponse response = new ApiExceptionResponse(message, HttpStatus.UNAUTHORIZED, LocalDateTime.now());

		return ResponseEntity.status(response.getStatus()).body(response);
	}

}
