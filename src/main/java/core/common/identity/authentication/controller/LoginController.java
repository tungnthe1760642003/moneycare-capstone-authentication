package core.common.identity.authentication.controller;


import core.common.identity.authentication.security.dto.LoginRequest;
import core.common.identity.authentication.security.dto.LoginResponse;
import core.common.identity.authentication.security.jwt.JwtAuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/login")
public class LoginController {

    private final JwtAuthService jwtAuthService;

    @PostMapping
    @Operation(tags = "Login Service", description = "You must log in with the correct information to successfully obtain the token information.")
    public ResponseEntity<LoginResponse> loginRequest(@Valid @RequestBody LoginRequest loginRequest, HttpServletResponse response) {
        final LoginResponse loginResponse = jwtAuthService.login(loginRequest, response);
        return ResponseEntity.ok(loginResponse);
    }
}