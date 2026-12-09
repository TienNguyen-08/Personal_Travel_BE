package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;

import java.util.Optional;

public interface UserAccountRepository {

    Optional<UserAccount> findByLogin(String login);

    boolean hasUsers();

    void lockForBootstrap();

    void saveNew(UserAccount account);
}
