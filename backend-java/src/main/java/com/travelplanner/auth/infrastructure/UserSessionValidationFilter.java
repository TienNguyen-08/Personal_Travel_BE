package com.travelplanner.auth.infrastructure;

import com.travelplanner.auth.application.AuthenticatedUser;
import com.travelplanner.auth.application.UserAccountRepository;
import com.travelplanner.auth.domain.UserAccount;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

final class UserSessionValidationFilter extends OncePerRequestFilter {

    private final UserAccountRepository users;
    private final SecurityProblemWriter problems;

    UserSessionValidationFilter(UserAccountRepository users, SecurityProblemWriter problems) {
        this.users = users;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser principal) {
            UserAccount current = users.findById(principal.id()).orElse(null);
            if (current == null || !current.login().equals(principal.login())
                    || current.admin() != principal.admin() || !current.updatedAt().equals(principal.updatedAt())) {
                if (request.getSession(false) != null) {
                    request.getSession(false).invalidate();
                }
                SecurityContextHolder.clearContext();
                problems.unauthorized(request, response);
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
