package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Profile("!test")
public class LoginService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public LoginService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser authenticate(String suppliedLogin, String password) {
        String login = suppliedLogin.trim().toLowerCase(Locale.ROOT);
        UserAccount account = users.findByLogin(login).orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(password, account.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return new AuthenticatedUser(account.id(), account.login(), account.admin(), account.updatedAt());
    }
}
