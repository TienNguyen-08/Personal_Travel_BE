package com.travelplanner.auth.api;

import com.travelplanner.auth.application.AuthenticatedUser;
import com.travelplanner.auth.application.InvalidCredentialsException;
import com.travelplanner.auth.application.LoginService;
import com.travelplanner.shared.error.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!test")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final LoginService loginService;
    private final SecurityContextRepository contextRepository;
    private final CsrfTokenRepository csrfTokens;

    public AuthController(LoginService loginService, SecurityContextRepository contextRepository,
            CsrfTokenRepository csrfTokens) {
        this.loginService = loginService;
        this.contextRepository = contextRepository;
        this.csrfTokens = csrfTokens;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Create or read the session CSRF token")
    public CsrfResponse csrf(@RequestAttribute("_csrf") CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with the bootstrap account", description = "Requires a session CSRF token from GET /api/v1/auth/csrf. The token is rotated after login.")
    @ApiResponses({
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    })
    public AuthResponse login(@Valid @RequestBody LoginRequest requestBody,
            HttpServletRequest request, HttpServletResponse response) {
        AuthenticatedUser user;
        try {
            user = loginService.authenticate(requestBody.login(), requestBody.password());
        } catch (InvalidCredentialsException exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid login or password.");
        }
        request.getSession(true);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(user, null, java.util.List.of());
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        csrfTokens.saveToken(null, request, response);
        return AuthResponse.from(user);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "End the current session", description = "Requires the current session CSRF token.")
    @ApiResponses({
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    })
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    @GetMapping("/me")
    @Operation(summary = "Read the authenticated user's ID and login")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    public AuthResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return AuthResponse.from(user);
    }
}
