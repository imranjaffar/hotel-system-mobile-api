package com.aurelia.hotel.controller;

import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.service.HotelOperationsService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HotelController {

    private final HotelOperationsService hotelService;

    public HotelController(HotelOperationsService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping("/state")
    public PropertySnapshot getState() {
        return hotelService.getSnapshot();
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents() {
        return hotelService.subscribe();
    }

    @PostMapping("/rooms")
    public Room createRoom(@RequestBody Map<String, Object> body) {
        return hotelService.createRoom(body);
    }

    @DeleteMapping("/rooms/{number}")
    public Map<String, Object> deleteRoom(@PathVariable String number) {
        return hotelService.deleteRoom(number);
    }

    @PatchMapping("/rooms/{number}")
    public Room updateRoom(@PathVariable String number, @RequestBody Map<String, Object> body) {
        return hotelService.updateRoom(number, body);
    }

    @PostMapping("/rooms/bulk-rate")
    public Map<String, Object> bulkUpdateRate(@RequestBody Map<String, Object> body) {
        return hotelService.bulkUpdateTierRate(body);
    }

    @PatchMapping("/property/settings")
    public Map<String, Object> updatePropertySettings(@RequestBody Map<String, Object> body) {
        return hotelService.updatePropertySettings(body);
    }

    @PatchMapping("/property/catalog")
    public PropertyCatalog updatePropertyCatalog(@RequestBody Map<String, Object> body) {
        return hotelService.updateCatalog(body);
    }

    @PostMapping("/reservations")
    public Reservation createReservation(@RequestBody Map<String, Object> body) {
        return hotelService.createReservation(body);
    }

    @PostMapping("/reservations/{id}/auto-checkin")
    public Reservation autoCheckIn(@PathVariable String id, @RequestBody(required = false) Map<String, String> body) {
        String preferredRoom = body != null ? body.get("roomNumber") : null;
        return hotelService.autoCheckIn(id, preferredRoom);
    }

    @PostMapping("/folios/{reservationId}/items")
    public FolioItem addFolioItem(@PathVariable String reservationId, @RequestBody Map<String, Object> body) {
        return hotelService.addFolioItem(reservationId, body);
    }

    @PostMapping("/folios/{reservationId}/settle")
    public FolioItem settleFolio(@PathVariable String reservationId, @RequestBody(required = false) Map<String, String> body) {
        String method = body != null ? body.get("paymentMethod") : null;
        return hotelService.settleFolio(reservationId, method);
    }

    @PostMapping("/reports/baseline")
    public AuditBaseline captureBaseline(@RequestBody(required = false) Map<String, String> body) {
        String label = body != null ? body.get("label") : null;
        return hotelService.captureAuditBaseline(label);
    }

    @GetMapping("/reports/diff")
    public ShiftDiffReport getShiftDiff() {
        return hotelService.computeShiftDiff();
    }

    @GetMapping("/bills/{reservationId}")
    public CustomerBillDto getCustomerBill(@PathVariable String reservationId) {
        return hotelService.generateCustomerBill(reservationId);
    }
}
