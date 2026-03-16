package core.common.identity.authentication.controller;

import core.common.identity.authentication.utils.CommonConstants;
import core.common.identity.authentication.utils.CookieUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class LogoutController {

//	@PostMapping
//	@Operation(tags = "Login Service", description = "You must log in with the correct information to successfully obtain the token information.")
//	public ResponseEntity<Void> logoutRequest() {
//		return new ResponseEntity<>(HttpStatus.OK);

//	}

    @PostMapping("/logout")
    @Operation(tags = "Authentication", description = "Logout user and clear authentication cookies.")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        
        CookieUtil.deleteCookie(CommonConstants.ACCESS_TOKEN, response);
        CookieUtil.deleteCookie("REFRESH_TOKEN", response);

        return ResponseEntity.ok().build();
    }
}
