package com.aurelia.hotel.service;

import com.aurelia.hotel.model.HotelModels.PropertyCatalog;
import com.aurelia.hotel.model.HotelModels.Room;
import com.aurelia.hotel.model.HotelModels.RoomTierDefinition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
@Transactional
public class RoomOperationsService {

    public Room createRoom(HotelOperationsService state, Map<String, Object> body) {
        synchronized (state) {
            String number = body.get("number") != null ? String.valueOf(body.get("number")).trim() : "";
            if (number.isBlank()) {
                throw new IllegalArgumentException("Room number is required");
            }
            boolean duplicateDb = state.persistence().findRoom(number).isPresent();
            if (duplicateDb) {
                throw new IllegalStateException("Room " + number + " already exists");
            }

            String defaultTier = state.catalog.roomTiers().isEmpty() ? "" : state.catalog.roomTiers().get(0).name();
            String tier = body.get("tier") instanceof String t && !t.isBlank() ? t.trim() : defaultTier;
            if (tier.isBlank()) {
                throw new IllegalArgumentException("Room tier is required when no room tiers are configured");
            }
            RoomTierDefinition tierDef = state.findTierDef(tier);

            int floor = body.get("floor") instanceof Number fn ? fn.intValue() : inferFloor(number);
            String defaultWing = (state.catalog.showHotelWing() && !state.catalog.wings().isEmpty()) ? state.catalog.wings().get(0) : "";
            String wing = body.containsKey("wing")
                    ? (body.get("wing") != null ? String.valueOf(body.get("wing")).trim() : "")
                    : defaultWing;
            BigDecimal nightlyRate = body.get("nightlyRate") instanceof Number rn && rn.doubleValue() >= 0
                    ? BigDecimal.valueOf(Math.round(rn.doubleValue()))
                    : (tierDef != null ? tierDef.defaultRateInr() : BigDecimal.ZERO);
            Integer gstRateOverride = body.get("gstRateOverride") instanceof Number gn && gn.intValue() >= 0
                    ? gn.intValue()
                    : null;
            int maxGuests = body.get("maxGuests") instanceof Number mg && mg.intValue() > 0
                    ? mg.intValue()
                    : (tierDef != null ? tierDef.defaultMaxGuests() : 0);
            int sqm = body.get("sqm") instanceof Number sq && sq.intValue() > 0
                    ? sq.intValue()
                    : (tierDef != null ? tierDef.defaultSqm() : 0);

            String defaultStatus = state.catalog.roomStatuses().isEmpty() ? "Available" : state.catalog.roomStatuses().get(0);
            String status = body.get("status") instanceof String s && !s.isBlank() ? s.trim() : defaultStatus;
            String defaultHk = state.catalog.housekeepingStates().isEmpty() ? "Inspected" : state.catalog.housekeepingStates().get(0);
            String hk = body.get("housekeeping") instanceof String h && !h.isBlank() ? h.trim() : defaultHk;
            String defaultAttendant = state.catalog.attendants().isEmpty() ? "Unassigned" : state.catalog.attendants().get(0);
            String attendant = body.get("assignedAttendant") instanceof String a && !a.isBlank() ? a.trim() : defaultAttendant;

            String wingPhoto = !wing.isBlank() && state.catalog.wingPhotos() != null ? state.catalog.wingPhotos().get(wing) : null;
            String image = body.get("image") instanceof String img && !img.isBlank()
                    ? img.trim()
                    : (tierDef != null && tierDef.image() != null ? tierDef.image() : wingPhoto);

            List<String> amenities = new ArrayList<>();
            if (body.get("amenities") instanceof List<?> rawAmenities) {
                for (Object item : rawAmenities) {
                    if (item != null && !String.valueOf(item).isBlank()) {
                        amenities.add(String.valueOf(item).trim());
                    }
                }
            }
            state.registerDynamicRoomOptions(tier, wing, status, hk, attendant, nightlyRate, sqm, maxGuests, image);

            Room created = new Room(
                    number, floor, wing, tier, nightlyRate, gstRateOverride, maxGuests, sqm,
                    status, hk, attendant, null, image, amenities, Instant.now()
            );
            state.persistence().saveRoom(created);
            state.recordAudit("Room Updates", "Room Created", "Created room " + number, number);
            state.broadcastSnapshotAfterCommit("room_created_" + number);
            state.persistCatalog();
            return created;
        }
    }

    private int inferFloor(String roomNumber) {
        String digits = roomNumber.replaceAll("[^0-9]", "");
        if (digits.length() >= 3) {
            return Integer.parseInt(digits.substring(0, digits.length() - 2));
        }
        return 1;
    }

    public Map<String, Object> deleteRoom(HotelOperationsService state, String roomNumber) {
        synchronized (state) {
            Room target = state.persistence().findRoom(roomNumber)
                    .orElseThrow(() -> new NoSuchElementException("Room not found: " + roomNumber));

            if ("Occupied".equalsIgnoreCase(target.status()) || target.currentReservationId() != null) {
                throw new IllegalStateException("Cannot delete room " + roomNumber + " while occupied or linked to an active booking");
            }
            state.persistence().deleteRoom(roomNumber);
            state.recordAudit("Room Updates", "Room Deleted", "Deleted room " + roomNumber, roomNumber);
            state.broadcastSnapshotAfterCommit("room_deleted_" + roomNumber);
            return Map.of("deleted", true, "roomNumber", roomNumber);
        }
    }

    public Room updateRoom(HotelOperationsService state, String roomNumber, Map<String, Object> body) {
        synchronized (state) {
            Room room = state.persistence().findRoom(roomNumber)
                    .orElseThrow(() -> new NoSuchElementException("Room not found: " + roomNumber));

                String nextStatus = body.get("status") instanceof String s && !s.isBlank()
                        ? s.trim()
                        : room.status();
                String nextHk = body.get("housekeeping") instanceof String hk && !hk.isBlank()
                        ? hk.trim()
                        : room.housekeeping();

                if (("Inspected".equalsIgnoreCase(nextHk) || "Clean".equalsIgnoreCase(nextHk))
                        && "Turnover".equalsIgnoreCase(nextStatus)) {
                    nextStatus = "Available";
                }
                if (room.currentReservationId() != null
                        && !room.currentReservationId().isBlank()
                        && !nextStatus.equalsIgnoreCase(room.status())) {
                    throw new IllegalStateException(
                            "Cannot change the occupancy status of room " + roomNumber
                                    + " while it is assigned to an active reservation"
                    );
                }

                BigDecimal nextRate = room.nightlyRateInr();
                if (body.get("nightlyRate") instanceof Number n) {
                    if (n.doubleValue() < 0) {
                        throw new IllegalArgumentException("nightlyRate must be nonnegative");
                    }
                    nextRate = BigDecimal.valueOf(Math.round(n.doubleValue()));
                }

                Integer nextGstOverride = room.gstRateOverridePct();
                if (body.containsKey("gstRateOverride")) {
                    Object raw = body.get("gstRateOverride");
                    if (raw instanceof Number gn) {
                        if (gn.intValue() < 0) {
                            throw new IllegalArgumentException("gstRateOverride must be nonnegative");
                        }
                        nextGstOverride = gn.intValue();
                    } else {
                        nextGstOverride = null;
                    }
                }

                String nextTier = body.get("tier") instanceof String t && !t.isBlank() ? t.trim() : room.tier();
                String nextWing = body.get("wing") instanceof String w ? w.trim() : room.wing();
                int nextFloor = body.get("floor") instanceof Number fl && fl.intValue() > 0 ? fl.intValue() : room.floor();
                int nextSqm = body.get("sqm") instanceof Number sq && sq.intValue() > 0 ? sq.intValue() : room.sqm();
                int nextMaxGuests = body.get("maxGuests") instanceof Number mg && mg.intValue() > 0 ? mg.intValue() : room.maxGuests();
                String nextAttendant = body.get("assignedAttendant") instanceof String att && !att.isBlank()
                        ? att.trim()
                        : room.assignedAttendant();
                String nextImage = body.get("image") instanceof String img && !img.isBlank() ? img.trim() : room.image();

                List<String> nextAmenities = room.amenities();
                if (body.get("amenities") instanceof List<?> rawList) {
                    List<String> parsed = new ArrayList<>();
                    for (Object item : rawList) {
                        if (item != null && !String.valueOf(item).isBlank()) parsed.add(String.valueOf(item).trim());
                    }
                    nextAmenities = List.copyOf(parsed);
                }

                state.registerDynamicRoomOptions(nextTier, nextWing, nextStatus, nextHk, nextAttendant, nextRate, nextSqm, nextMaxGuests, nextImage);

                Room updated = new Room(
                        room.number(), nextFloor, nextWing, nextTier, nextRate, nextGstOverride,
                        nextMaxGuests, nextSqm, nextStatus, nextHk, nextAttendant, room.currentReservationId(),
                        nextImage, nextAmenities, Instant.now()
                );
                state.persistence().saveRoom(updated);
            // Persist dynamically registered catalog options.
            state.persistCatalog();
                boolean rateChanged = !java.util.Objects.equals(room.nightlyRateInr(), nextRate)
                        || !java.util.Objects.equals(room.gstRateOverridePct(), nextGstOverride);
                if (rateChanged) {
                    state.recordAudit("Rate Changes", "Room Rate Updated", "Updated rate for room " + roomNumber, roomNumber);
                }
                boolean roomDetailsChanged = !java.util.Objects.equals(room.housekeeping(), nextHk)
                        || !java.util.Objects.equals(room.status(), nextStatus)
                        || !java.util.Objects.equals(room.tier(), nextTier)
                        || !java.util.Objects.equals(room.wing(), nextWing)
                        || room.floor() != nextFloor
                        || room.maxGuests() != nextMaxGuests
                        || room.sqm() != nextSqm
                        || !java.util.Objects.equals(room.assignedAttendant(), nextAttendant)
                        || !java.util.Objects.equals(room.image(), nextImage)
                        || !java.util.Objects.equals(room.amenities(), nextAmenities);
                if (roomDetailsChanged) {
                    state.recordAudit("Room Updates", "Room Updated", "Updated room " + roomNumber, roomNumber);
                }
                state.broadcastSnapshotAfterCommit("room_" + roomNumber + "_updated");
                return updated;
        }
    }

    public Map<String, Object> bulkUpdateTierRate(HotelOperationsService state, Map<String, Object> body) {
        synchronized (state) {
            String tier = body.get("tier") != null ? String.valueOf(body.get("tier")).trim() : "";
            if (tier.isBlank()) {
                throw new IllegalArgumentException("Room tier/category is required");
            }
            Object rawRate = body.get("nightlyRate");
            if (!(rawRate instanceof Number rateNum) || rateNum.doubleValue() < 0) {
                throw new IllegalArgumentException("Valid nightlyRate is required");
            }
            BigDecimal nextRate = BigDecimal.valueOf(Math.round(rateNum.doubleValue()));
            boolean hasOverrideKey = body.containsKey("gstRateOverride");
            Object rawOverride = body.get("gstRateOverride");
            Integer overridePct = null;
            if (rawOverride instanceof Number n) {
                if (n.intValue() < 0) {
                    throw new IllegalArgumentException("gstRateOverride must be nonnegative");
                }
                overridePct = n.intValue();
            }

            int updatedCount = state.persistence().updateRoomTierRate(
                    tier, nextRate, hasOverrideKey, overridePct);

            List<RoomTierDefinition> updatedTiers = new ArrayList<>();
            for (RoomTierDefinition definition : state.catalog.roomTiers()) {
                if (definition.name().equalsIgnoreCase(tier)) {
                    updatedTiers.add(new RoomTierDefinition(definition.name(), nextRate, definition.rackRateInr(), definition.defaultSqm(), definition.defaultMaxGuests(), definition.image()));
                } else {
                    updatedTiers.add(definition);
                }
            }
            state.catalog = new PropertyCatalog(
                    updatedTiers, state.catalog.wings(), state.catalog.wingPhotos(), state.catalog.showHotelWing(),
                    state.catalog.roomStatuses(), state.catalog.housekeepingStates(),
                    state.catalog.idTypes(), state.catalog.loyaltyTiers(), state.catalog.bookingSources(), state.catalog.paymentMethods(),
                    state.catalog.folioCategories(), state.catalog.attendants(), state.catalog.gstSlabsPct()
            );

            state.recordAudit("Rate Changes", "Tier Rate Updated", "Updated tariff for " + tier, tier);
            state.broadcastSnapshotAfterCommit("bulk_rate_" + tier);
            state.persistCatalog();

            return Map.of("updatedCount", updatedCount, "tier", tier, "nightlyRate", nextRate);
        }
    }
}
