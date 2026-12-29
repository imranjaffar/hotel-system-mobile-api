package com.aurelia.hotel.service;

import com.aurelia.hotel.repository.HotelMigrationRepository;
import com.aurelia.hotel.persistence.LegacySnapshotEntity;
import com.aurelia.hotel.repository.LegacySnapshotRepository;
import com.aurelia.hotel.repository.ReservationRepository;
import com.aurelia.hotel.repository.RoomRepository;
import com.aurelia.hotel.persistence.RoomEntity;
import com.aurelia.hotel.repository.MaintenanceTicketRepository;
import com.aurelia.hotel.persistence.MaintenanceTicketEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import({HotelTypedPersistenceService.class, HotelTypedPersistenceServiceTest.MapperConfiguration.class})
class HotelTypedPersistenceServiceTest {
    @Autowired private HotelTypedPersistenceService persistence;
    @Autowired private LegacySnapshotRepository legacyRepository;
    @Autowired private HotelMigrationRepository migrationRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private MaintenanceTicketRepository ticketRepository;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void importsLegacyPayloadOnceWithoutChangingSourceRowAndKeepsAmenitiesAndCheckoutFields() {
        String oldPayload = """
            {
              "propertyName":"Legacy Inn",
              "propertyGstin":"GST-OLD",
              "propertyAddress":"Old address",
              "catalog":{"roomTiers":[],"wings":[],"wingPhotos":{},"showHotelWing":false,
                "roomStatuses":[],"housekeepingStates":[],"idTypes":[],"loyaltyTiers":[],"bookingSources":[],
                "paymentMethods":[],"folioCategories":[],"attendants":[],"gstSlabsPct":[]},
              "rooms":[{"number":"101","floor":1,"wing":"North","tier":"Deluxe","nightlyRateInr":2500,
                "gstRateOverridePct":5,"maxGuests":2,"sqm":30,"status":"Available","housekeeping":"Clean",
                "assignedAttendant":"Maya","currentReservationId":null,"image":null,
                "amenities":["Balcony","Sea view"],"lastUpdated":null}],
              "reservations":[{"id":"res-1","confirmationCode":"CNF-1","guestName":"Guest","guestPhone":"123",
                "guestEmail":"guest@example.test","idType":"Passport","idLast4":"1234","companyGstin":null,
                "loyaltyTier":"Silver","source":"Direct","roomTier":"Deluxe","roomNumber":"101",
                "checkInDate":"2026-12-01","checkOutDate":"2026-12-02","nights":1,"nightlyRateInr":2500,
                "stage":"Checked-Out","idVerified":true,"cardOrUpiPreAuth":true,"digitalKeyIssued":false,
                "digitalKeyCode":null,"checkedOut":true,"checkedOutAt":null,
                "checkoutPaymentMethod":"Card","digitalKeyDisabled":true}]
            }

            """;
        legacyRepository.saveAndFlush(new LegacySnapshotEntity("default", oldPayload));

        persistence.migrateLegacySnapshotOnce();
        persistence.migrateLegacySnapshotOnce();

        assertEquals(oldPayload, legacyRepository.findByLegacyKey("default").orElseThrow().getPayload());
        assertTrue(migrationRepository.existsByMigrationId("hotel-state-to-typed-v1"));
        assertEquals(1, roomRepository.count());
        assertEquals(java.util.List.of("Balcony", "Sea view"),
                roomRepository.findByNumber("101").orElseThrow().getAmenities());
        var imported = reservationRepository.findByReservationKey("res-1").orElseThrow();
        assertTrue(imported.isCheckedOut());
        assertEquals("Card", imported.getCheckoutPaymentMethod());
        assertTrue(imported.getDigitalKeyDisabled());
    }

    @Test
    void operationalCollectionsAreFetchedAsDatabasePages() {
        roomRepository.save(new RoomEntity("201", 2, null, "Standard", java.math.BigDecimal.valueOf(100),
                null, 2, 20, "Available", "Clean", null, null, null, java.util.List.of(), null));
        roomRepository.save(new RoomEntity("202", 2, null, "Deluxe", java.math.BigDecimal.valueOf(150),
                null, 2, 25, "Occupied", "Clean", null, null, null, java.util.List.of(), null));
        ticketRepository.save(new MaintenanceTicketEntity("ticket-1", "201", null, null, "Lamp",
                "Replace lamp", "Normal", "Open", null, java.time.Instant.now(), null));

        var firstRoomPage = persistence.pageRecords("rooms", com.aurelia.hotel.model.HotelModels.Room.class,
                0, 1, "", "");
        var ticketPage = persistence.pageRecords("maintenanceTickets",
                com.aurelia.hotel.model.HotelModels.MaintenanceTicket.class, 0, 10, "", "open");

        assertEquals(1, firstRoomPage.items().size());
        assertEquals(2, firstRoomPage.totalElements());
        assertEquals("201", firstRoomPage.items().get(0).number());
        assertEquals(1, ticketPage.items().size());
        assertEquals("ticket-1", ticketPage.items().get(0).id());
    }

    @TestConfiguration
    static class MapperConfiguration {
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
    }
}
