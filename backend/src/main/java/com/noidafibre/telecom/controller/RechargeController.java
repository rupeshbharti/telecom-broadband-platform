package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.RechargeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/recharges")
@RequiredArgsConstructor
public class RechargeController {

    private final RechargeService rechargeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #req.subscriberId())")
    public ResponseEntity<RechargeDto> initiateRecharge(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody RechargeDto.CreateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rechargeService.initiateRecharge(req, idempotencyKey, actor.getUsername()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public PagedResponse<RechargeDto> listRecharges(
            @RequestParam(required = false) Long subscriberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String circle,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return rechargeService.listRecharges(subscriberId, status, circle, from, to, page, size, sort);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public PagedResponse<RechargeDto> myRecharges(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        if (principal.getSubscriberId() == null) {
            throw new BusinessValidationException("No subscriber profile linked to this user");
        }
        return rechargeService.listRecharges(principal.getSubscriberId(), null, null, null, null, page, size, sort);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isRechargeOwner(authentication, #id)")
    public RechargeDto getRecharge(@PathVariable Long id) {
        return rechargeService.getRecharge(id);
    }
}
