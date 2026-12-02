package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PlanDto;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.PlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public PagedResponse<PlanDto> listPlans(
            @RequestParam(required = false) String circle,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer validity,
            @RequestParam(required = false) BigDecimal minDataGb,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "true") Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "price,asc") String sort) {
        return planService.listPlans(circle, minPrice, maxPrice, validity, minDataGb, q, activeOnly, page, size, sort);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public PlanDto getPlan(@PathVariable Long id, @RequestParam(required = false) String circle) {
        return planService.getPlan(id, circle);
    }

    @GetMapping("/compare")
    @PreAuthorize("isAuthenticated()")
    public PlanDto.ComparisonResponse comparePlans(
            @RequestParam List<Long> ids,
            @RequestParam(required = false) String circle) {
        return planService.comparePlans(ids, circle);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlanDto> createPlan(
            @Valid @RequestBody PlanDto.CreateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(planService.createPlan(req, actor.getUsername()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PlanDto updatePlan(
            @PathVariable Long id,
            @Valid @RequestBody PlanDto.UpdateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return planService.updatePlan(id, req, actor.getUsername());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlan(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        planService.deleteOrDeactivatePlan(id, actor.getUsername());
    }
}
