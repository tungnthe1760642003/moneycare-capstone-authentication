package core.common.identity.authentication.exceptions;

import core.common.identity.authentication.controller.LoginController;
import core.common.identity.authentication.exceptions.global.AccountBlockedException;
import core.common.identity.authentication.exceptions.global.AccountDeletedException;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@RestControllerAdvice(basePackageClasses = LoginController.class)
public class LoginControllerAdvice {

	@ExceptionHandler(BadCredentialsException.class)
	ResponseEntity<ApiExceptionResponse> handleBadCredentialsException(BadCredentialsException exception) {
		// Translate "Bad credentials" to Vietnamese
		String message = "Tên đăng nhập hoặc mật khẩu không chính xác";
		final ApiExceptionResponse response = new ApiExceptionResponse(message, HttpStatus.UNAUTHORIZED, LocalDateTime.now());

		return ResponseEntity.status(response.getStatus()).body(response);
	}

	@ExceptionHandler(AccountBlockedException.class)
	ResponseEntity<ApiExceptionResponse> handleAccountBlockedException(AccountBlockedException exception) {
		final ApiExceptionResponse response = new ApiExceptionResponse(exception.getMessage(), HttpStatus.FORBIDDEN, LocalDateTime.now());

		return ResponseEntity.status(response.getStatus()).body(response);
	}

	@ExceptionHandler(AccountDeletedException.class)
	ResponseEntity<ApiExceptionResponse> handleAccountDeletedException(AccountDeletedException exception) {

		final ApiExceptionResponse response = new ApiExceptionResponse(exception.getMessage(), HttpStatus.GONE, LocalDateTime.now());

		return ResponseEntity.status(response.getStatus()).body(response);
	}

}

