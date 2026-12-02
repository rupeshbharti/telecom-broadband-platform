package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.CircleDto;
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

@RestController
@RequestMapping("/api/v1/circles")
@RequiredArgsConstructor
public class CircleController {

    private final CircleAndTowerService service;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<CircleDto> listCircles() {
        return service.listCircles();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CircleDto> createCircle(
            @Valid @RequestBody CircleDto.Request req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createCircle(req, actor.getUsername()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CircleDto updateCircle(
            @PathVariable Long id,
            @Valid @RequestBody CircleDto.Request req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return service.updateCircle(id, req, actor.getUsername());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCircle(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        service.deleteCircle(id, actor.getUsername());
    }
}
