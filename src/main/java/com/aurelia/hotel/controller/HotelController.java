package com.aurelia.hotel.controller;

import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.service.HotelOperationsService;
import com.aurelia.hotel.service.RolePermissionService;
import com.aurelia.hotel.utility.PaginationSupport;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HotelController {

    private final HotelOperationsService hotelService;

    private RolePermissionService rolePermissionService;

    public HotelController(
            HotelOperationsService hotelService,
            RolePermissionService rolePermissionService) {

        this.hotelService = hotelService;
        this.rolePermissionService = rolePermissionService;
    }
    @GetMapping("/state")
    @PreAuthorize(
            "@rolePermissionService.hasPermission(authentication, 'dashboard.view')"
    )
    public Object getState(
            @RequestParam(required = false) String collection,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status,
            Authentication authentication) {

        if (collection == null || collection.isBlank()) {
            return hotelService.getSummary();
        }

        String requestedCollection =
                collection.trim().toLowerCase(Locale.ROOT);

        if (requestedCollection.equals("folioitems")
                || requestedCollection.equals("folio-items")) {

            if (!rolePermissionService.hasPermission(
                    authentication,
                    "billing.view")) {

                throw new AccessDeniedException(
                        "Billing permission required"
                );
            }
        }

        if (requestedCollection.equals("reservations")
                && !rolePermissionService.hasPermission(
                authentication,
                "reservations.view")) {

            throw new AccessDeniedException(
                    "Reservation viewing permission required"
            );
        }
        return switch (requestedCollection) {

            case "rooms" ->
                    hotelService.getPagedRecords(
                            "rooms", Room.class,
                            page, size, search, status
                    );

            case "reservations" ->
                    hotelService.getPagedRecords(
                            "reservations", Reservation.class,
                            page, size, search, status
                    );

            case "folioitems", "folio-items" ->
                    hotelService.getPagedRecords(
                            "folioItems", FolioItem.class,
                            page, size, search, ""
                    );

            default -> throw new IllegalArgumentException(
                    "Unsupported collection: " + collection
            );
        };
    }


    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'dashboard.view')")
    public SseEmitter streamEvents() {
        return hotelService.subscribe();
    }

    @PostMapping("/rooms")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'rooms.manage')")
    public Room createRoom(@RequestBody Map<String, Object> body) {
        return hotelService.createRoom(body);
    }

    @DeleteMapping("/rooms/{number}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'rooms.manage')")
    public Map<String, Object> deleteRoom(@PathVariable String number) {
        return hotelService.deleteRoom(number);
    }

    @PatchMapping("/rooms/{number}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'rooms.manage')")
    public Room updateRoom(@PathVariable String number, @RequestBody Map<String, Object> body) {
        return hotelService.updateRoom(number, body);
    }

    @PatchMapping("/housekeeping/rooms/{number}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'housekeeping.manage')")
    public Room updateHousekeepingRoom(@PathVariable String number, @RequestBody Map<String, Object> body) {
        if (body.isEmpty() || body.keySet().stream()
                .anyMatch(key -> !java.util.Set.of("housekeeping", "assignedAttendant").contains(key))) {
            throw new IllegalArgumentException("Only housekeeping status and attendant can be changed here");
        }
        return hotelService.updateRoom(number, body);
    }

    @PostMapping("/rooms/bulk-rate")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'rates.manage')")
    public Map<String, Object> bulkUpdateRate(@RequestBody Map<String, Object> body) {
        return hotelService.bulkUpdateTierRate(body);
    }

    @PatchMapping("/property/settings")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'settings.manage')")
    public Map<String, Object> updatePropertySettings(@RequestBody Map<String, Object> body) {
        return hotelService.updatePropertySettings(body);
    }

    @PatchMapping("/property/catalog")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'settings.manage')")
    public PropertyCatalog updatePropertyCatalog(@RequestBody Map<String, Object> body) {
        return hotelService.updateCatalog(body);
    }

    @PostMapping("/reservations")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'reservations.manage')")
    public Reservation createReservation(@RequestBody Map<String, Object> body) {
        return hotelService.createReservation(body);
    }

    @PostMapping("/reservations/{id}/auto-checkin")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'reservations.manage')")
    public Reservation autoCheckIn(@PathVariable String id, @RequestBody(required = false) Map<String, String> body) {
        String preferredRoom = body != null ? body.get("roomNumber") : null;
        return hotelService.autoCheckIn(id, preferredRoom);
    }

    @PostMapping("/folios/{reservationId}/items")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'billing.manage')")
    public FolioItem addFolioItem(@PathVariable String reservationId, @RequestBody Map<String, Object> body) {
        return hotelService.addFolioItem(reservationId, body);
    }

    @PostMapping("/folios/{reservationId}/settle")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'billing.manage')")
    public FolioItem settleFolio(@PathVariable String reservationId, @RequestBody(required = false) Map<String, String> body) {
        String method = body != null ? body.get("paymentMethod") : null;
        return hotelService.settleFolio(reservationId, method);
    }

    @PostMapping("/reports/baseline")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'reports.view')")
    public AuditBaseline captureBaseline(@RequestBody(required = false) Map<String, String> body) {
        String label = body != null ? body.get("label") : null;
        return hotelService.captureAuditBaseline(label);
    }

    @GetMapping("/reports/diff")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'reports.view')")
    public ShiftDiffReport getShiftDiff() {
        return hotelService.computeShiftDiff();
    }

    @GetMapping("/bills/{reservationId}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'billing.view')")
    public CustomerBillDto getCustomerBill(@PathVariable String reservationId) {
        return hotelService.generateCustomerBill(reservationId);
    }
}
