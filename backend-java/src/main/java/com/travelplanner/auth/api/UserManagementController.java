package com.travelplanner.auth.api;

import com.travelplanner.auth.application.AuthenticatedUser;
import com.travelplanner.auth.application.UserManagementService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Profile("local")
@RequestMapping("/api/v1/users")
public class UserManagementController {

    private final UserManagementService users;

    public UserManagementController(UserManagementService users) {
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateUserRequest request) {
        return UserResponse.from(users.create(actor, request.login(), request.password()));
    }

    @GetMapping
    public UserPageResponse list(@AuthenticationPrincipal AuthenticatedUser actor,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return UserPageResponse.from(users.list(actor, page, size), page, size);
    }

    @GetMapping("/{id}")
    public UserResponse get(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id) {
        return UserResponse.from(users.get(actor, id));
    }

    @PatchMapping("/{id}")
    public UserResponse update(@AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id, @RequestBody UpdateUserRequest request) {
        return UserResponse.from(users.update(actor, id, request.login(), request.password()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id) {
        users.delete(actor, id);
    }
}
