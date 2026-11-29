package org.example.lab1.controller;

import lombok.RequiredArgsConstructor;
import org.example.lab1.batch.CsvImportService;
import org.example.lab1.batch.ImportAcceptedResponse;
import org.example.lab1.batch.ImportStatusResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** ADMIN-only REST API запускає імпорт і повертає лічильники виконання для опитування. */
@RestController
@RequestMapping("/api/admin/imports")
@RequiredArgsConstructor
public class CsvImportController {
    private final CsvImportService importService;

    @PostMapping(consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImportAcceptedResponse> start(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean allowRerun) {
        var execution = importService.start(file, allowRerun);
        String statusUrl = "/api/admin/imports/" + execution.getId();
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new ImportAcceptedResponse(execution.getId(), statusUrl));
    }

    @GetMapping("/{executionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ImportStatusResponse status(@PathVariable long executionId) {
        return importService.status(executionId);
    }
}
