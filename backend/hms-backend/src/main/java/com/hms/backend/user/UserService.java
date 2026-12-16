package com.hms.backend.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final AppUserRepository users;
    private final AppRoleRepository roles;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository users,
                       AppRoleRepository roles,
                       PasswordEncoder passwordEncoder) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(AppUser::getUsername, String.CASE_INSENSITIVE_ORDER))
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> listRoleNames() {
        return roles.findAll().stream().map(AppRole::getName).sorted().toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles(resolveRoles(request.roles()));

        return UserResponse.from(users.save(user));
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request, String actingUsername) {
        AppUser user = find(id);
        String email = request.email().trim();

        if (!user.getEmail().equalsIgnoreCase(email) && users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        Set<AppRole> newRoles = resolveRoles(request.roles());

        // Safety: an admin must not lock themselves out by dropping their own ADMIN role
        boolean isSelf = user.getUsername().equalsIgnoreCase(actingUsername);
        boolean hadAdmin = user.roleNames().contains("ADMIN");
        boolean keepsAdmin = newRoles.stream().anyMatch(r -> "ADMIN".equals(r.getName()));
        if (isSelf && hadAdmin && !keepsAdmin) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You cannot remove your own ADMIN role");
        }

        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setRoles(newRoles);
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public UserResponse setActive(UUID id, boolean active, String actingUsername) {
        AppUser user = find(id);

        if (!active && user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You cannot deactivate your own account");
        }

        user.setActive(active);
        if (active) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void resetPassword(UUID id, String newPassword) {
        AppUser user = find(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
    }

    private AppUser find(UUID id) {
        return users.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Set<AppRole> resolveRoles(Set<String> names) {
        Set<AppRole> result = new HashSet<>();
        for (String name : names) {
            String roleName = name.trim().toUpperCase();
            AppRole role = roles.findByName(roleName)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Unknown role: " + roleName));
            result.add(role);
        }
        return result;
    }
}