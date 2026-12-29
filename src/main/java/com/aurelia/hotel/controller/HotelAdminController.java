package com.aurelia.hotel.controller;

import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.service.HotelOperationsService;
import com.aurelia.hotel.utility.PaginationSupport;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HotelAdminController {

    private final HotelOperationsService hotelService;

    public HotelAdminController(HotelOperationsService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping("/permissions/mine")
    public List<String> getMyPermissions(Authentication authentication) {
        return authentication.getAuthorities().stream()
            .findFirst()
            .map(authority -> hotelService.getPermissionsForRole(authority.getAuthority()))
            .orElse(List.of());
    }

    @GetMapping("/maintenance/tickets")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.view')")
    public Object getMaintenanceTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status
    ) {
        return hotelService.getPagedRecords(
                "maintenanceTickets", MaintenanceTicket.class, page, size, search, status);
    }

    @PostMapping("/maintenance/tickets")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.manage')")
    public MaintenanceTicket createMaintenanceTicket(@RequestBody Map<String, Object> body) {
        return hotelService.createMaintenanceTicket(body);
    }

    @PatchMapping("/maintenance/tickets/{id}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.manage')")
    public MaintenanceTicket updateMaintenanceTicket(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return hotelService.updateMaintenanceTicket(id, body);
    }

    @GetMapping("/maintenance/assets")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.view')")
    public Object getMaintenanceAssets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status
    ) {
        return hotelService.getPagedRecords(
                "maintenanceAssets", MaintenanceAsset.class, page, size, search, status);
    }

    @PostMapping("/maintenance/assets")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.manage')")
    public MaintenanceAsset createMaintenanceAsset(@RequestBody Map<String, Object> body) {
        return hotelService.createMaintenanceAsset(body);
    }

    @PatchMapping("/maintenance/assets/{id}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'maintenance.manage')")
    public MaintenanceAsset updateMaintenanceAsset(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return hotelService.updateMaintenanceAsset(id, body);
    }

    @GetMapping("/crm/guests")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'crm.view')")
    public Object getGuestProfiles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search
    ) {
        return hotelService.getPagedGuestCrmRecords(page, size, search);
    }

    @PatchMapping("/crm/guests/{id}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'crm.manage')")
    public GuestProfile updateGuestProfile(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return hotelService.updateGuestProfile(id, body);
    }

    @GetMapping("/admin/permissions")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public Object getPermissionDefinitions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search
    ) {
        return PaginationSupport.paginate(
                hotelService.getPermissionDefinitions(),
                page,
                size,
                search,
                permission -> PaginationSupport.matches(
                        search,
                        permission.key(),
                        permission.label(),
                        permission.description()
                ),
                permission -> true
        );
    }

    @GetMapping("/admin/roles")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public Object getRoleDefinitions(
            @RequestParam(defaultValue = "-1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search
    ) {
        return PaginationSupport.paginate(
                hotelService.getRoleDefinitions(),
                page,
                size,
                search,
                role -> PaginationSupport.matches(search, role.name()),
                role -> true
        );
    }

    @PutMapping("/admin/roles/{name}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public RoleDefinition updateRolePermissions(
            @PathVariable String name,
            @RequestBody Map<String, List<String>> body) {
        return hotelService.updateRolePermissions(name, body.get("permissions"));
    }



}
