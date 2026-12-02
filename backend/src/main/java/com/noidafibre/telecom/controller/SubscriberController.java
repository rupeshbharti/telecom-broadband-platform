package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.SubscriberDto;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.SubscriberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/subscribers")
@RequiredArgsConstructor
public class SubscriberController {

    private final SubscriberService subscriberService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public PagedResponse<SubscriberDto> searchSubscribers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String circle,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id,asc") String sort) {
        return subscriberService.searchSubscribers(q, circle, status, page, size, sort);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public SubscriberDto getMyProfile(@AuthenticationPrincipal AppUserPrincipal principal) {
        if (principal.getSubscriberId() == null) {
            throw new BusinessValidationException("No subscriber profile linked to this user");
        }
        return subscriberService.getSubscriber(principal.getSubscriberId());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #id)")
    public SubscriberDto getSubscriber(@PathVariable Long id) {
        return subscriberService.getSubscriber(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public ResponseEntity<SubscriberDto> createSubscriber(
            @Valid @RequestBody SubscriberDto.CreateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(subscriberService.createSubscriber(req, actor.getUsername()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #id)")
    public SubscriberDto updateSubscriber(
            @PathVariable Long id,
            @Valid @RequestBody SubscriberDto.UpdateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return subscriberService.updateSubscriber(id, req, actor.getUsername());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubscriber(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        subscriberService.softDeleteSubscriber(id, actor.getUsername());
    }

    @GetMapping("/{id}/plan-history")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #id)")
    public PagedResponse<SubscriberDto.PlanChangeDto> getPlanHistory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return subscriberService.getPlanHistory(id, page, size);
    }
}
