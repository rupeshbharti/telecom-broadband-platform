package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.CircleDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.CircleAndTowerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TowerController {

    private final CircleAndTowerService service;

    @GetMapping("/towers")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public PagedResponse<CircleDto.TowerDto> listTowers(
            @RequestParam(required = false) String circle,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "towerCode,asc") String sort) {
        return service.listTowers(circle, status, q, page, size, sort);
    }

    @PostMapping("/towers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CircleDto.TowerDto> createTower(
            @Valid @RequestBody CircleDto.TowerRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTower(req, actor.getUsername()));
    }

    @PutMapping("/towers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CircleDto.TowerDto updateTower(
            @PathVariable Long id,
            @Valid @RequestBody CircleDto.TowerRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return service.updateTower(id, req, actor.getUsername());
    }

    @GetMapping("/admin/data-quality/unmatched-towers")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CircleDto.UnmatchedTowerSummary> getUnmatchedTowers() {
        return service.getUnmatchedTowers();
    }

    @PostMapping("/admin/data-quality/unmatched-towers/{rawCode}/map")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> mapUnmatchedTower(
            @PathVariable String rawCode,
            @RequestParam Long towerId,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return service.mapUnmatchedTower(rawCode, towerId, actor.getUsername());
    }
}
