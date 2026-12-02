package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.ImportDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.repository.ImportRejectionRepository;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.CsvImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/imports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminImportController {

    private final CsvImportService csvImportService;
    private final ImportRejectionRepository rejectionRepository;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportDto.Summary uploadCsv(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AppUserPrincipal actor) {
        return csvImportService.importCsv(file, actor.getUsername());
    }

    @GetMapping("/rejections")
    public PagedResponse<ImportDto.RejectionDto> listRejections(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "createdAt", Set.of("id", "createdAt", "batchId"));
        Page<ImportDto.RejectionDto> result = rejectionRepository.findAll(pageable)
                .map(r -> new ImportDto.RejectionDto(
                        r.getId(), r.getBatchId(), r.getRowNumber(), r.getRawContent(), r.getReason(), r.getCreatedAt()));
        return PagedResponse.from(result, sort);
    }
}
