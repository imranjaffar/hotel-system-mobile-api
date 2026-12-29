package com.aurelia.hotel.service;

import com.aurelia.hotel.model.HotelModels.Reservation;
import com.aurelia.hotel.model.HotelModels.GuestCrmRecord;
import com.aurelia.hotel.model.HotelModels.MaintenanceTicket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import({
    HotelTypedPersistenceService.class,
    RoomOperationsService.class,
    HotelOperationsService.class,
    HotelOperationsServiceTest.MapperConfiguration.class
})
class HotelOperationsServiceTest {

    @Autowired
    private HotelOperationsService service;

    @BeforeEach
    void setUp() {
        service.initializePersistence();
        service.createRoom(Map.of(
            "number", "101",
            "tier", "Standard",
            "nightlyRate", 6000,
            "gstRateOverride", 0,
            "maxGuests", 2,
            "sqm", 30,
            "status", "Available",
            "housekeeping", "Clean"
        ));
    }

    @Test
    void assigningRoomToReservationReservesItForThatGuest() {
        Reservation reservation = createReservation("Asha", "101");

        assertEquals("Reserved", service.getSnapshot().rooms().get(0).status());
        assertEquals(
            reservation.id(),
            service.getSnapshot().rooms().get(0).currentReservationId()
        );
    }

    @Test
    void anotherReservationCannotCheckIntoRoomReservedForDifferentGuest() {
        createReservation("Asha", "101");
        Reservation otherGuest = createReservation("Ravi", null);

        assertThrows(
            IllegalStateException.class,
            () -> service.autoCheckIn(otherGuest.id(), "101")
        );
    }

    @Test
    void assignedRoomCannotBeMarkedAvailableManually() {
        createReservation("Asha", "101");

        assertThrows(
            IllegalStateException.class,
            () -> service.updateRoom("101", Map.of("status", "Available"))
        );
    }

    @Test
    void extendingStayUpdatesDatesNightsAndFolio() {
        Reservation reservation = service.autoCheckIn(
            createReservation("Asha", "101").id(),
            null
        );
        String initialCheckout = reservation.checkOutDate();
        int initialNights = reservation.nights();
        double initialRoomCharges = service.getSnapshot().folioItems().stream()
            .filter(item -> item.reservationId().equals(reservation.id()))
            .filter(item -> "Room Charge".equals(item.category()))
            .mapToDouble(item -> item.amountInr().doubleValue())
            .sum();

        Reservation extended = service.extendStay(reservation.id(), 2);

        assertEquals(initialNights + 2, extended.nights());
        assertEquals(
            java.time.LocalDate.parse(initialCheckout).plusDays(2).toString(),
            extended.checkOutDate()
        );
        double updatedRoomCharges = service.getSnapshot().folioItems().stream()
            .filter(item -> item.reservationId().equals(reservation.id()))
            .filter(item -> "Room Charge".equals(item.category()))
            .mapToDouble(item -> item.amountInr().doubleValue())
            .sum();
        assertEquals(initialRoomCharges + 12000, updatedRoomCharges);
    }

    @Test
    void movingGuestReleasesOldRoomAndOccupiesCleanDestination() {
        service.createRoom(Map.of(
            "number", "102",
            "tier", "Standard",
            "nightlyRate", 6000,
            "gstRateOverride", 0,
            "maxGuests", 2,
            "sqm", 30,
            "status", "Available",
            "housekeeping", "Inspected"
        ));
        Reservation reservation = service.autoCheckIn(
            createReservation("Asha", "101").id(),
            null
        );

        Reservation moved = service.moveReservation(reservation.id(), "102");

        assertEquals("102", moved.roomNumber());
        assertEquals("Available", service.getSnapshot().rooms().stream()
            .filter(room -> room.number().equals("101"))
            .findFirst()
            .orElseThrow()
            .status());
        assertEquals("Dirty", service.getSnapshot().rooms().stream()
            .filter(room -> room.number().equals("101"))
            .findFirst()
            .orElseThrow()
            .housekeeping());
        assertEquals(reservation.id(), service.getSnapshot().rooms().stream()
            .filter(room -> room.number().equals("102"))
            .findFirst()
            .orElseThrow()
            .currentReservationId());
        assertEquals("Occupied", service.getSnapshot().rooms().stream()
            .filter(room -> room.number().equals("102"))
            .findFirst()
            .orElseThrow()
            .status());
    }

    @Test
    void guestCrmAggregatesVisitsAndPersistsEditablePreferences() {
        Reservation reservation = createReservation("Asha", "101");

        GuestCrmRecord guest = service.getGuestCrmRecords().get(0);
        assertEquals(1, guest.visits().size());
        assertEquals(reservation.id(), guest.visits().get(0).id());

        var updated = service.updateGuestProfile(
            guest.profile().id(),
            Map.of("preferences", java.util.List.of("High floor", "Quiet room"), "notes", "Returning guest")
        );

        assertEquals(java.util.List.of("High floor", "Quiet room"), updated.preferences());
        assertEquals("Returning guest", updated.notes());
    }

    @Test
    void maintenanceTicketCanBeAssignedAndCompletedAndNightAuditIsRecorded() {
        MaintenanceTicket ticket = service.createMaintenanceTicket(Map.of(
            "title", "Air conditioner inspection",
            "roomNumber", "101",
            "priority", "High"
        ));
        MaintenanceTicket assigned = service.updateMaintenanceTicket(ticket.id(), Map.of(
            "assignedTo", "Maintenance",
            "status", "Assigned"
        ));
        assertEquals("Assigned", assigned.status());

        MaintenanceTicket completed = service.updateMaintenanceTicket(
            ticket.id(),
            Map.of("status", "Completed")
        );
        assertEquals("Completed", completed.status());

        var audit = service.runNightAudit(LocalDate.now());
        assertEquals(1, service.getNightAudits().size());
        assertEquals(0, audit.openMaintenanceTickets());
        assertTrue(service.getAuditLog().stream().anyMatch(entry ->
            "Maintenance".equals(entry.category()) && entry.action().contains("Ticket")
        ));
    }

    @Test
    void rolePermissionsAreEditableAndRejectUnknownPermissionKeys() {
        assertTrue(service.hasRolePermission("MANAGER", "nightAudit.run"));
        assertThrows(
            IllegalArgumentException.class,
            () -> service.updateRolePermissions("RECEPTION", java.util.List.of("unknown.permission"))
        );
        assertEquals(
            java.util.List.of("dashboard.view"),
            service.updateRolePermissions("RECEPTION", java.util.List.of("dashboard.view")).permissions()
        );
    }

    private Reservation createReservation(String guestName, String roomNumber) {
        Map<String, Object> body = new HashMap<>();
        body.put("guestName", guestName);
        body.put("roomTier", "Standard");
        if (roomNumber != null) body.put("roomNumber", roomNumber);
        return service.createReservation(body);
    }

    @TestConfiguration
    static class MapperConfiguration {
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
