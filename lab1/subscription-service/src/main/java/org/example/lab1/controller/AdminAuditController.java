package org.example.lab1.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.lab1.audit.AuditHistoryEntry;
import org.example.lab1.audit.AuditHistoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ADMIN endpoint повертає хронологію змін сутності з автором і часом кожної ревізії. */
@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
public class AdminAuditController {
    private final AuditHistoryService auditHistoryService;

    @GetMapping("/{entity}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditHistoryEntry> history(@PathVariable String entity, @PathVariable long id) {
        return auditHistoryService.history(entity, id);
    }
}
