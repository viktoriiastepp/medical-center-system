package com.medicalcenter.controller;

import com.medicalcenter.dto.AuditEntryResponse;
import com.medicalcenter.model.Role;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.AccessControlService;
import com.medicalcenter.service.AuditService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;
    private final AccessControlService access;
    private final CurrentUserService currentUser;

    public AuditController(AuditService auditService, AccessControlService access, CurrentUserService currentUser) {
        this.auditService = auditService;
        this.access = access;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<AuditEntryResponse> list(@RequestParam(name = "entityId", required = false) String entityId) {
        access.requireRole(currentUser.current(), "view the audit log", Role.FINANCE, Role.ADMIN);
        var entries = entityId == null ? auditService.findAll() : auditService.findForEntity(entityId);
        return entries.stream().map(AuditEntryResponse::from).toList();
    }
}
