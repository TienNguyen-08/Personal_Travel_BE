package com.travelplanner.auth.infrastructure;

import com.travelplanner.auth.application.UserAccountRepository;
import com.travelplanner.auth.domain.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import com.travelplanner.auth.application.UserPage;

@Repository
@Profile("!test")
class UserAccountPersistence implements UserAccountRepository {

    private static final long BOOTSTRAP_LOCK = 0x4245313031L;
    private final JpaUserRepository users;
    private final JdbcTemplate jdbcTemplate;

    UserAccountPersistence(JpaUserRepository users, JdbcTemplate jdbcTemplate) {
        this.users = users;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<UserAccount> findByLogin(String login) {
        return users.findByLogin(login).map(UserEntity::toAccount);
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return users.findById(id).map(UserEntity::toAccount);
    }

    @Override
    public UserPage findPage(int page, int size) {
        var result = users.findAll(PageRequest.of(page, size, Sort.by("login").ascending().and(Sort.by("id"))));
        return new UserPage(result.getContent().stream().map(UserEntity::toAccount).toList(), result.getTotalElements());
    }

    @Override
    public boolean hasUsers() {
        return users.count() > 0;
    }

    @Override
    public void lockForBootstrap() {
        jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", resultSet -> {
            resultSet.next();
            return null;
        }, BOOTSTRAP_LOCK);
    }

    @Override
    public void saveNew(UserAccount account) {
        users.saveAndFlush(new UserEntity(account));
    }

    @Override
    public void save(UserAccount account) {
        users.saveAndFlush(new UserEntity(account));
    }

    @Override
    public void delete(UUID id) {
        users.deleteById(id);
        users.flush();
    }
}
