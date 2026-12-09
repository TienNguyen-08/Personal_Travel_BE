package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository {

    Optional<UserAccount> findByLogin(String login);

    Optional<UserAccount> findById(UUID id);

    UserPage findPage(int page, int size);

    boolean hasUsers();

    void lockForBootstrap();

    void saveNew(UserAccount account);

    void save(UserAccount account);

    void delete(UUID id);
}
