package com.travelplanner.auth.infrastructure;

import com.travelplanner.auth.domain.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
class UserEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120, unique = true)
    private String login;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "is_admin", nullable = false)
    private boolean admin;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserEntity() {
    }

    UserEntity(UserAccount account) {
        this.id = account.id();
        this.login = account.login();
        this.passwordHash = account.passwordHash();
        this.admin = account.admin();
        this.createdAt = account.createdAt();
        this.updatedAt = account.updatedAt();
    }

    UserAccount toAccount() {
        return new UserAccount(id, login, passwordHash, admin, createdAt, updatedAt);
    }
}
