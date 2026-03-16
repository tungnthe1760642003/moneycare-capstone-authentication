package core.common.identity.authentication.exceptions.global;

import core.common.identity.authentication.exceptions.OtpException;
import core.common.identity.authentication.exceptions.RegistrationException;
import core.common.identity.authentication.security.dto.ErrorResponse;
import core.common.identity.authentication.security.dto.OtpErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    // Xử lý AccountBlockedException với mã trạng thái 403 (Forbidden)
    @ExceptionHandler(AccountBlockedException.class)
    public ResponseEntity<ErrorResponse> handleAccountBlockedException(AccountBlockedException ex) {
        log.warn("[GLOBAL] AccountBlockedException caught: {}", ex.getMessage());
        ErrorResponse errorResponse = new ErrorResponse(403, ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    // Xử lý AccountDeletedException với mã trạng thái 410 (Gone)
    @ExceptionHandler(AccountDeletedException.class)
    public ResponseEntity<ErrorResponse> handleAccountDeletedException(AccountDeletedException ex) {
        log.warn("[GLOBAL] AccountDeletedException caught: {}", ex.getMessage());
        ErrorResponse errorResponse = new ErrorResponse(410, ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.GONE);
    }

    // Xử lý RegistrationException với mã trạng thái 400 (Bad Request)
    @ExceptionHandler(RegistrationException.class)
    public ResponseEntity<ErrorResponse> handleRegistrationException(RegistrationException ex) {
        ErrorResponse errorResponse = new ErrorResponse(400, ex.getErrorMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    // Xử lý OtpException với mã trạng thái 400 (Bad Request) + code để FE xử lý
    @ExceptionHandler(OtpException.class)
    public ResponseEntity<OtpErrorResponse> handleOtpException(OtpException ex) {
        log.warn("[GLOBAL] OtpException caught: code={}, message={}", ex.getCode(), ex.getMessage());
        OtpErrorResponse errorResponse = new OtpErrorResponse(400, ex.getCode(), ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    // Xử lý IllegalStateException với mã trạng thái 400 (Bad Request)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException ex) {
        // Tạo đối tượng ErrorResponse
        ErrorResponse errorResponse = new ErrorResponse(400, ex.getMessage());

        // Trả về đối tượng ErrorResponse và mã trạng thái 400
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    // Xử lý NullPointerException với mã trạng thái 500 (Internal Server Error)
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<ErrorResponse> handleNullPointerException(NullPointerException ex) {
        ErrorResponse errorResponse = new ErrorResponse(500, "Lỗi hệ thống");
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(InvalidInputException ex) {
        ErrorResponse errorResponse = new ErrorResponse(400, ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(AuthenticationFailedException ex) {
        ErrorResponse errorResponse = new ErrorResponse(401, ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);    }
    // Xử lý cho Exception chung
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex) {
        // Xác định status code động dựa trên loại exception
        HttpStatus status = determineHttpStatus(ex);

        // Gọi phương thức helper để tạo response
        return buildResponse(ex, status);
    }

    private HttpStatus determineHttpStatus(Exception ex) {
        if (ex instanceof CustomNotFoundException) {
            return HttpStatus.NOT_FOUND;
        } else if (ex instanceof InvalidInputException) {
            return HttpStatus.BAD_REQUEST;
        } else if (ex instanceof UnauthorizedException) {
            return HttpStatus.UNAUTHORIZED;
        } else {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    private ResponseEntity<ErrorResponse> buildResponse(Exception ex, HttpStatus status) {
        ErrorResponse errorResponse = new ErrorResponse(
                status.value(),         // status code (int)
                ex.getMessage());

        return ResponseEntity
                .status(status)     // set HTTP status
                .body(errorResponse); // set body
    }

}