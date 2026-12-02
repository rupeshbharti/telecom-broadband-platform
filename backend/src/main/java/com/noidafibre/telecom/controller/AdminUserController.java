package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.AuthDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.entity.AppUser;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.exception.DuplicateResourceException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.repository.AppUserRepository;
import com.noidafibre.telecom.repository.SubscriberRepository;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.AuditService;
import com.noidafibre.telecom.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "username", "role", "createdAt");

    private final AppUserRepository userRepository;
    private final SubscriberRepository subscriberRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @GetMapping
    public PagedResponse<AuthDto.UserProfile> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id,asc") String sort) {
        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "id", ALLOWED_SORTS);
        Page<AuthDto.UserProfile> result = userRepository.findAll(pageable).map(AuthService::toUserProfile);
        return PagedResponse.from(result, sort);
    }

    @PostMapping
    public ResponseEntity<AuthDto.UserProfile> createUser(
            @Valid @RequestBody AuthDto.AdminUserCreateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        if (userRepository.existsByUsername(req.username().trim())) {
            throw new DuplicateResourceException("Username already exists: " + req.username());
        }
        Subscriber sub = req.subscriberId() != null
                ? subscriberRepository.findByIdAndDeletedAtIsNull(req.subscriberId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subscriber not found: " + req.subscriberId()))
                : null;

        AppUser user = AppUser.builder()
                .username(req.username().trim())
                .passwordHash(passwordEncoder.encode(req.password()))
                .role(req.role())
                .subscriber(sub)
                .enabled(true)
                .build();
        AppUser saved = userRepository.save(user);
        auditService.log("APP_USER", saved.getId(), "CREATE", actor.getUsername(), "Created user with role " + saved.getRole());
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthService.toUserProfile(saved));
    }

    @PutMapping("/{id}")
    public AuthDto.UserProfile updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AuthDto.AdminUserUpdateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        if (Objects.equals(id, actor.getUserId())) {
            if (!"ADMIN".equals(req.role()) || !req.enabled()) {
                throw new BusinessValidationException("An admin cannot demote or disable their own account");
            }
        }
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setRole(req.role());
        user.setEnabled(req.enabled());
        AppUser saved = userRepository.save(user);
        auditService.log("APP_USER", saved.getId(), "UPDATE", actor.getUsername(),
                "Updated role=" + saved.getRole() + ", enabled=" + saved.getEnabled());
        return AuthService.toUserProfile(saved);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disableUser(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        if (Objects.equals(id, actor.getUserId())) {
            throw new BusinessValidationException("An admin cannot disable their own account");
        }
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setEnabled(false);
        userRepository.save(user);
        auditService.log("APP_USER", id, "DISABLE", actor.getUsername(), "Disabled user " + user.getUsername());
    }
}
