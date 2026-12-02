package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.UsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UsageController {

    private final UsageService usageService;

    @GetMapping("/usage/me")
    @PreAuthorize("hasRole('USER')")
    public RechargeDto.UsageSummaryResponse getMyUsage(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        if (principal.getSubscriberId() == null) {
            throw new BusinessValidationException("No subscriber profile linked to this user");
        }
        return usageService.getUsageSummary(principal.getSubscriberId(), startDate, endDate);
    }

    @GetMapping("/subscribers/{id}/usage")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #id)")
    public RechargeDto.UsageSummaryResponse getSubscriberUsage(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return usageService.getUsageSummary(id, startDate, endDate);
    }

    @PostMapping("/usage")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RechargeDto.UsageRecordDto> ingestUsage(
            @RequestParam Long subscriberId,
            @RequestParam(required = false) String towerCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate usageDate,
            @RequestParam BigDecimal dataUsedMb,
            @RequestParam(defaultValue = "1") int sessionCount) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usageService.ingestUsageRecord(subscriberId, towerCode, usageDate, dataUsedMb, sessionCount));
    }
}
