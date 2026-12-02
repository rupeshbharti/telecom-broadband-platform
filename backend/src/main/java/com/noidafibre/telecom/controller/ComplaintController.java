package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.ComplaintDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.ComplaintService;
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
@RequestMapping("/api/v1/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;

    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isSubscriberOwner(authentication, #req.subscriberId())")
    public ResponseEntity<ComplaintDto> createComplaint(
            @Valid @RequestBody ComplaintDto.CreateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(complaintService.createComplaint(req, actor.getUsername()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public PagedResponse<ComplaintDto> searchComplaints(
            @RequestParam(required = false) Long subscriberId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String circle,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return complaintService.searchComplaints(subscriberId, q, status, source, circle, category, from, to, page, size, sort);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public PagedResponse<ComplaintDto> myComplaints(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        if (principal.getSubscriberId() == null) {
            throw new BusinessValidationException("No subscriber profile linked to this user");
        }
        return complaintService.searchComplaints(
                principal.getSubscriberId(), null, null, null, null, null, null, null, page, size, sort);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') or @bola.isComplaintOwner(authentication, #id)")
    public ComplaintDto getComplaintDetail(@PathVariable Long id) {
        return complaintService.getComplaintDetail(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public ComplaintDto updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDto.StatusUpdateRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return complaintService.updateStatus(id, req, actor.getUsername());
    }

    @PostMapping("/{id}/merge")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public ComplaintDto mergeComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDto.MergeRequest req,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return complaintService.mergeIntoParent(id, req, actor.getUsername());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComplaint(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        complaintService.softDeleteComplaint(id, actor.getUsername());
    }
}
