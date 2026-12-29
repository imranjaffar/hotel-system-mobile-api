package com.aurelia.hotel.controller;

import com.aurelia.hotel.model.HotelModels.AuditLogEntry;
import com.aurelia.hotel.model.HotelModels.NightAuditRecord;
import com.aurelia.hotel.service.HotelOperationsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AuditController {

    private final HotelOperationsService hotelService;

    public AuditController(HotelOperationsService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping("/audit/log")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'audit.view')")
    public Object getAuditLog(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String category
    ) {
        return hotelService.getPagedRecords("auditLog", AuditLogEntry.class, page, size, search, category);
    }

    @GetMapping("/night-audit")
    @PreAuthorize(
            "@rolePermissionService.hasPermission(authentication, 'nightAudit.view')"
    )
    public Object getNightAudits(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search) {

        return hotelService.getPagedRecords(
                "nightAudits",
                NightAuditRecord.class,
                page,
                size,
                search,
                ""
        );
    }

    @PostMapping("/night-audit")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'nightAudit.run')")
    public NightAuditRecord runNightAudit(
            @RequestBody(required = false) Map<String, String> body) {
        String date = body == null ? null : body.get("businessDate");
        return hotelService.runNightAudit(date == null || date.isBlank() ? null : LocalDate.parse(date));
    }
}
