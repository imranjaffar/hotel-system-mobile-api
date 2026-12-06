package com.aurelia.hotel.service;

import com.aurelia.hotel.model.HotelModels;
import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.model.HotelState;
import com.aurelia.hotel.persistence.HotelStateEntity;
import com.aurelia.hotel.persistence.HotelStateRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class HotelOperationsService {

    private static final String STATE_ID = "default";

    private final HotelStateRepository stateRepository;
    private final ObjectMapper objectMapper;
    private String propertyName = "";
    private String propertyGstin = "";
    private String propertyAddress = "";
    private GstConfig gstConfig;
    private PropertyCatalog catalog = emptyCatalog();

    private final List<Room> rooms = new CopyOnWriteArrayList<>();
    private final List<Reservation> reservations = new CopyOnWriteArrayList<>();
    private final List<FolioItem> folioItems = new CopyOnWriteArrayList<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private AuditBaseline auditBaseline;

    public HotelOperationsService(HotelStateRepository stateRepository, ObjectMapper objectMapper) {
        this.stateRepository = stateRepository;
        this.objectMapper = objectMapper;
    }

    private static PropertyCatalog emptyCatalog() {
        return new PropertyCatalog(
            new ArrayList<>(), new ArrayList<>(), new LinkedHashMap<>(), false,
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
            new ArrayList<>()
        );
    }

    @PostConstruct
    public synchronized void loadState() {
        stateRepository.findById(STATE_ID).ifPresentOrElse(entity -> {
            try {
                applyState(objectMapper.readValue(entity.getPayload(), HotelState.class));
            } catch (JacksonException e) {
                throw new IllegalStateException("Could not read persisted hotel state", e);
            }
        }, this::persistState);
    }

    private void applyState(HotelState state) {
        propertyName = state.propertyName() == null ? "" : state.propertyName();
        propertyGstin = state.propertyGstin() == null ? "" : state.propertyGstin();
        propertyAddress = state.propertyAddress() == null ? "" : state.propertyAddress();
        gstConfig = state.gstConfig();
        catalog = state.catalog() == null ? emptyCatalog() : state.catalog();
        rooms.clear();
        if (state.rooms() != null) rooms.addAll(state.rooms());
        reservations.clear();
        if (state.reservations() != null) reservations.addAll(state.reservations());
        folioItems.clear();
        if (state.folioItems() != null) folioItems.addAll(state.folioItems());
        auditBaseline = state.auditBaseline();
    }

    private void persistState() {
        HotelState state = new HotelState(
            propertyName, propertyGstin, propertyAddress, gstConfig, catalog,
            List.copyOf(rooms), List.copyOf(reservations), List.copyOf(folioItems), auditBaseline
        );
        try {
            stateRepository.save(new HotelStateEntity(STATE_ID, objectMapper.writeValueAsString(state)));
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not serialize hotel state for persistence", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Could not persist hotel state", e);
        }
    }

    private void addIfAbsent(List<String> list, String value) {
        if (value == null || value.isBlank()) return;
        String trimmed = value.trim();
        boolean exists = list.stream().anyMatch(x -> x.equalsIgnoreCase(trimmed));
        if (!exists) {
            list.add(trimmed);
        }
    }

    private void registerDynamicRoomOptions(
        String tier,
        String wing,
        String status,
        String housekeeping,
        String attendant,
        BigDecimal rate,
        int sqm,
        int maxGuests,
        String image
    ) {
        if (tier != null && !tier.isBlank() && !"Any Available".equalsIgnoreCase(tier.trim())) {
            String trimmedTier = tier.trim();
            boolean exists = catalog.roomTiers().stream().anyMatch(t -> t.name().equalsIgnoreCase(trimmedTier));
            if (!exists) {
                BigDecimal effectiveRate = rate != null && rate.compareTo(BigDecimal.ZERO) > 0
                    ? rate
                    : BigDecimal.ZERO;
                catalog.roomTiers().add(new RoomTierDefinition(
                    trimmedTier,
                    effectiveRate,
                    effectiveRate.multiply(BigDecimal.valueOf(1.15)).setScale(0, RoundingMode.HALF_UP),
                    Math.max(sqm, 0),
                    Math.max(maxGuests, 0),
                    image
                ));
            }
        }
        addIfAbsent(catalog.wings(), wing);
        addIfAbsent(catalog.roomStatuses(), status);
        addIfAbsent(catalog.housekeepingStates(), housekeeping);
        addIfAbsent(catalog.attendants(), attendant);
    }

    private RoomTierDefinition findTierDef(String tierName) {
        if (tierName == null || tierName.isBlank()) return null;
        return catalog.roomTiers().stream()
            .filter(t -> t.name().equalsIgnoreCase(tierName.trim()))
            .findFirst()
            .orElse(null);
    }

    private AuditBaseline buildBaselineSnapshot(String label) {
        return new AuditBaseline(
            Instant.now(),
            label,
            propertyName,
            propertyGstin,
            gstConfig,
            copyCatalog(catalog),
            List.copyOf(rooms),
            List.copyOf(reservations),
            List.copyOf(folioItems)
        );
    }

    private PropertyCatalog copyCatalog(PropertyCatalog source) {
        return new PropertyCatalog(
            new ArrayList<>(source.roomTiers()),
            new ArrayList<>(source.wings()),
            new LinkedHashMap<>(source.wingPhotos()),
            source.showHotelWing(),
            new ArrayList<>(source.roomStatuses()),
            new ArrayList<>(source.housekeepingStates()),
            new ArrayList<>(source.idTypes()),
            new ArrayList<>(source.loyaltyTiers()),
            new ArrayList<>(source.bookingSources()),
            new ArrayList<>(source.paymentMethods()),
            new ArrayList<>(source.folioCategories()),
            new ArrayList<>(source.attendants()),
            new ArrayList<>(source.gstSlabsPct())
        );
    }

    public synchronized PropertySnapshot getSnapshot() {
        return new PropertySnapshot(
            propertyName,
            propertyGstin,
            propertyAddress,
            gstConfig,
            catalog,
            "INR",
            List.copyOf(rooms),
            List.copyOf(reservations),
            List.copyOf(folioItems),
            auditBaseline,
            Instant.now()
        );
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("connected").data(getSnapshot()));
        } catch (IOException ignored) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    private void broadcastSnapshot(String reason) {
        PropertySnapshot snapshot = getSnapshot();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("state_update").data(Map.of("reason", reason, "snapshot", snapshot)));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }

    public synchronized Room createRoom(Map<String, Object> body) {
        String number = body.get("number") != null ? String.valueOf(body.get("number")).trim() : "";
        if (number.isBlank()) {
            throw new IllegalArgumentException("Room number is required");
        }
        boolean duplicate = rooms.stream().anyMatch(r -> r.number().equalsIgnoreCase(number));
        if (duplicate) {
            throw new IllegalStateException("Room " + number + " already exists");
        }

        String defaultTier = catalog.roomTiers().isEmpty() ? "" : catalog.roomTiers().get(0).name();
        String tier = body.get("tier") instanceof String t && !t.isBlank() ? t.trim() : defaultTier;
        if (tier.isBlank()) {
            throw new IllegalArgumentException("Room tier is required when no room tiers are configured");
        }
        RoomTierDefinition tierDef = findTierDef(tier);

        int floor = body.get("floor") instanceof Number fn ? fn.intValue() : inferFloor(number);
        String defaultWing = (catalog.showHotelWing() && !catalog.wings().isEmpty()) ? catalog.wings().get(0) : "";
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

        String defaultStatus = catalog.roomStatuses().isEmpty() ? "Available" : catalog.roomStatuses().get(0);
        String status = body.get("status") instanceof String s && !s.isBlank() ? s.trim() : defaultStatus;
        String defaultHk = catalog.housekeepingStates().isEmpty() ? "Inspected" : catalog.housekeepingStates().get(0);
        String hk = body.get("housekeeping") instanceof String h && !h.isBlank() ? h.trim() : defaultHk;
        String defaultAttendant = catalog.attendants().isEmpty() ? "Unassigned" : catalog.attendants().get(0);
        String attendant = body.get("assignedAttendant") instanceof String a && !a.isBlank() ? a.trim() : defaultAttendant;

        String wingPhoto = !wing.isBlank() && catalog.wingPhotos() != null ? catalog.wingPhotos().get(wing) : null;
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
        registerDynamicRoomOptions(tier, wing, status, hk, attendant, nightlyRate, sqm, maxGuests, image);

        Room created = new Room(
            number,
            floor,
            wing,
            tier,
            nightlyRate,
            gstRateOverride,
            maxGuests,
            sqm,
            status,
            hk,
            attendant,
            null,
            image,
            amenities,
            Instant.now()
        );
        rooms.add(created);
        rooms.sort(Comparator.comparing(Room::number));
        persistState();
        broadcastSnapshot("room_created_" + number);
        return created;
    }

    private int inferFloor(String roomNumber) {
        String digits = roomNumber.replaceAll("[^0-9]", "");
        if (digits.length() >= 3) {
            return Integer.parseInt(digits.substring(0, 1));
        }
        return 1;
    }

    public synchronized Map<String, Object> deleteRoom(String roomNumber) {
        Room target = rooms.stream()
            .filter(r -> r.number().equals(roomNumber))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Room not found: " + roomNumber));

        if ("Occupied".equalsIgnoreCase(target.status()) || target.currentReservationId() != null) {
            throw new IllegalStateException("Cannot delete room " + roomNumber + " while occupied or linked to an active booking");
        }
        rooms.remove(target);
        persistState();
        broadcastSnapshot("room_deleted_" + roomNumber);
        return Map.of("deleted", true, "roomNumber", roomNumber);
    }

    public synchronized Room updateRoom(String roomNumber, Map<String, Object> body) {
        for (int i = 0; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            if (!r.number().equals(roomNumber)) continue;

            String nextStatus = body.get("status") instanceof String s && !s.isBlank()
                ? s.trim()
                : r.status();
            String nextHk = body.get("housekeeping") instanceof String hk && !hk.isBlank()
                ? hk.trim()
                : r.housekeeping();

            if (("Inspected".equalsIgnoreCase(nextHk) || "Clean".equalsIgnoreCase(nextHk))
                && "Turnover".equalsIgnoreCase(nextStatus)) {
                nextStatus = "Available";
            }

            BigDecimal nextRate = body.get("nightlyRate") instanceof Number n
                ? BigDecimal.valueOf(Math.round(n.doubleValue()))
                : r.nightlyRateInr();

            Integer nextGstOverride = r.gstRateOverridePct();
            if (body.containsKey("gstRateOverride")) {
                Object raw = body.get("gstRateOverride");
                nextGstOverride = (raw instanceof Number gn) ? gn.intValue() : null;
            }

            String nextTier = body.get("tier") instanceof String t && !t.isBlank()
                ? t.trim()
                : r.tier();
            String nextWing = body.get("wing") instanceof String w ? w.trim() : r.wing();
            int nextFloor = body.get("floor") instanceof Number fl && fl.intValue() > 0 ? fl.intValue() : r.floor();
            int nextSqm = body.get("sqm") instanceof Number sq && sq.intValue() > 0 ? sq.intValue() : r.sqm();
            int nextMaxGuests = body.get("maxGuests") instanceof Number mg && mg.intValue() > 0 ? mg.intValue() : r.maxGuests();
            String nextAttendant = body.get("assignedAttendant") instanceof String att && !att.isBlank()
                ? att.trim()
                : r.assignedAttendant();
            String nextImage = body.get("image") instanceof String img && !img.isBlank() ? img.trim() : r.image();

            List<String> nextAmenities = r.amenities();
            if (body.get("amenities") instanceof List<?> rawList) {
                List<String> parsed = new ArrayList<>();
                for (Object item : rawList) {
                    if (item != null && !String.valueOf(item).isBlank()) parsed.add(String.valueOf(item).trim());
                }
                nextAmenities = List.copyOf(parsed);
            }

            registerDynamicRoomOptions(nextTier, nextWing, nextStatus, nextHk, nextAttendant, nextRate, nextSqm, nextMaxGuests, nextImage);

            Room updated = new Room(
                r.number(), nextFloor, nextWing, nextTier, nextRate, nextGstOverride,
                nextMaxGuests, nextSqm, nextStatus, nextHk, nextAttendant, r.currentReservationId(),
                nextImage, nextAmenities, Instant.now()
            );
            rooms.set(i, updated);
            persistState();
            broadcastSnapshot("room_" + roomNumber + "_updated");
            return updated;
        }
        throw new NoSuchElementException("Room not found: " + roomNumber);
    }

    public synchronized Map<String, Object> bulkUpdateTierRate(Map<String, Object> body) {
        String tier = body.get("tier") != null ? String.valueOf(body.get("tier")).trim() : "";
        if (tier.isBlank()) {
            throw new IllegalArgumentException("Room tier/category is required");
        }
        Number rateNum = (Number) body.get("nightlyRate");
        if (rateNum == null || rateNum.doubleValue() < 0) {
            throw new IllegalArgumentException("Valid nightlyRate is required");
        }
        BigDecimal nextRate = BigDecimal.valueOf(Math.round(rateNum.doubleValue()));
        boolean hasOverrideKey = body.containsKey("gstRateOverride");
        Object rawOverride = body.get("gstRateOverride");
        Integer overridePct = (rawOverride instanceof Number n) ? n.intValue() : null;

        int updatedCount = 0;
        Instant now = Instant.now();
        for (int i = 0; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            if (r.tier().equalsIgnoreCase(tier)) {
                Integer nextGst = hasOverrideKey ? overridePct : r.gstRateOverridePct();
                rooms.set(i, new Room(
                    r.number(), r.floor(), r.wing(), r.tier(), nextRate, nextGst,
                    r.maxGuests(), r.sqm(), r.status(), r.housekeeping(), r.assignedAttendant(),
                    r.currentReservationId(), r.image(), r.amenities(), now
                ));
                updatedCount++;
            }
        }

        List<RoomTierDefinition> updatedTiers = new ArrayList<>();
        for (RoomTierDefinition def : catalog.roomTiers()) {
            if (def.name().equalsIgnoreCase(tier)) {
                updatedTiers.add(new RoomTierDefinition(def.name(), nextRate, def.rackRateInr(), def.defaultSqm(), def.defaultMaxGuests(), def.image()));
            } else {
                updatedTiers.add(def);
            }
        }
        this.catalog = new PropertyCatalog(
            updatedTiers, catalog.wings(), catalog.wingPhotos(), catalog.showHotelWing(),
            catalog.roomStatuses(), catalog.housekeepingStates(),
            catalog.idTypes(), catalog.loyaltyTiers(), catalog.bookingSources(), catalog.paymentMethods(),
            catalog.folioCategories(), catalog.attendants(), catalog.gstSlabsPct()
        );

        persistState();
        broadcastSnapshot("bulk_rate_" + tier);
        return Map.of("updatedCount", updatedCount, "tier", tier, "nightlyRate", nextRate);
    }

    public synchronized Map<String, Object> updatePropertySettings(Map<String, Object> body) {
        if (gstConfig == null && body.get("gstConfig") instanceof Map<?, ?> cfg) {
            for (String key : List.of(
                "lowSlabMax", "midSlabMax", "midSlabRate", "highSlabRate", "diningGstRate", "spaGstRate"
            )) {
                if (!(cfg.get(key) instanceof Number)) {
                    throw new IllegalArgumentException("All GST settings must be numeric when configuring GST for the first time");
                }
            }
        }
        if (body.get("propertyName") instanceof String name && !name.isBlank()) {
            this.propertyName = name.trim();
        }
        if (body.get("propertyGstin") instanceof String gstin && !gstin.isBlank()) {
            this.propertyGstin = gstin.trim().toUpperCase();
        }
        if (body.get("propertyAddress") instanceof String addr && !addr.isBlank()) {
            this.propertyAddress = addr.trim();
        }
        if (body.get("gstConfig") instanceof Map<?, ?> cfg) {
            BigDecimal low = cfg.get("lowSlabMax") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : gstConfig.lowSlabMaxInr();
            BigDecimal mid = cfg.get("midSlabMax") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : gstConfig.midSlabMaxInr();
            int midRate = cfg.get("midSlabRate") instanceof Number n
                ? n.intValue() : gstConfig.midSlabRatePct();
            int highRate = cfg.get("highSlabRate") instanceof Number n
                ? n.intValue() : gstConfig.highSlabRatePct();
            int diningRate = cfg.get("diningGstRate") instanceof Number n
                ? n.intValue() : gstConfig.diningGstRatePct();
            int spaRate = cfg.get("spaGstRate") instanceof Number n
                ? n.intValue() : gstConfig.spaGstRatePct();
            this.gstConfig = new GstConfig(low, mid, midRate, highRate, diningRate, spaRate);
        }
        persistState();
        broadcastSnapshot("property_settings_updated");
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("propertyName", propertyName);
        settings.put("propertyGstin", propertyGstin);
        settings.put("propertyAddress", propertyAddress);
        settings.put("gstConfig", gstConfig);
        return settings;
    }

    @SuppressWarnings("unchecked")
    public synchronized PropertyCatalog updateCatalog(Map<String, Object> body) {
        List<RoomTierDefinition> roomTiers = catalog.roomTiers();
        if (body.get("roomTiers") instanceof List<?> rawTiers) {
            List<RoomTierDefinition> nextTiers = new ArrayList<>();
            for (Object item : rawTiers) {
                if (item instanceof Map<?, ?> m && m.get("name") != null) {
                    String name = String.valueOf(m.get("name")).trim();
                    if (name.isBlank()) continue;
                    BigDecimal defRate = m.get("defaultRate") instanceof Number n ? BigDecimal.valueOf(n.doubleValue())
                        : (m.get("defaultRateInr") instanceof Number n2 ? BigDecimal.valueOf(n2.doubleValue()) : BigDecimal.ZERO);
                    BigDecimal rack = m.get("rackRate") instanceof Number n ? BigDecimal.valueOf(n.doubleValue())
                        : (m.get("rackRateInr") instanceof Number n2 ? BigDecimal.valueOf(n2.doubleValue()) : defRate);
                    int sqm = m.get("defaultSqm") instanceof Number n ? n.intValue() : 0;
                    int maxG = m.get("defaultMaxGuests") instanceof Number n ? n.intValue() : 0;
                    String image = m.get("image") instanceof String img && !img.isBlank() ? img.trim() : null;
                    nextTiers.add(new RoomTierDefinition(name, defRate, rack, sqm, maxG, image));
                }
            }
            if (!nextTiers.isEmpty()) {
                roomTiers = nextTiers;
                Map<String, String> tierPhotoMap = new HashMap<>();
                for (RoomTierDefinition td : roomTiers) {
                    if (td.image() != null && !td.image().isBlank()) {
                        tierPhotoMap.put(td.name().toLowerCase(), td.image());
                    }
                }
                for (int i = 0; i < rooms.size(); i++) {
                    Room r = rooms.get(i);
                    String tierPhoto = tierPhotoMap.get(r.tier().toLowerCase());
                    if (tierPhoto != null && (r.image() == null || r.image().isBlank() || r.image().startsWith("/images/"))) {
                        rooms.set(i, new Room(
                            r.number(), r.floor(), r.wing(), r.tier(),
                            r.nightlyRateInr(), r.gstRateOverridePct(), r.maxGuests(), r.sqm(),
                            r.status(), r.housekeeping(), r.assignedAttendant(), r.currentReservationId(),
                            tierPhoto, r.amenities(), Instant.now()
                        ));
                    }
                }
            }
        }

        List<FolioCategoryDefinition> folioCats = catalog.folioCategories();
        if (body.get("folioCategories") instanceof List<?> rawCats) {
            List<FolioCategoryDefinition> nextCats = new ArrayList<>();
            for (Object item : rawCats) {
                if (item instanceof Map<?, ?> m && m.get("name") != null) {
                    String name = String.valueOf(m.get("name")).trim();
                    if (name.isBlank()) continue;
                    String sac = m.get("sacCode") != null && !String.valueOf(m.get("sacCode")).isBlank()
                        ? String.valueOf(m.get("sacCode")).trim()
                        : null;
                    String type = "credit".equalsIgnoreCase(String.valueOf(m.get("type"))) ? "credit" : "charge";
                    nextCats.add(new FolioCategoryDefinition(name, sac, type));
                }
            }
            if (!nextCats.isEmpty()) folioCats = nextCats;
        }

        List<Integer> slabs = catalog.gstSlabsPct();
        if (body.get("gstSlabsPct") instanceof List<?> rawSlabs) {
            List<Integer> nextSlabs = new ArrayList<>();
            for (Object o : rawSlabs) {
                if (o instanceof Number n) nextSlabs.add(n.intValue());
            }
            if (!nextSlabs.isEmpty()) slabs = nextSlabs;
        }

        Map<String, String> wingPhotos = catalog.wingPhotos() != null
            ? new LinkedHashMap<>(catalog.wingPhotos())
            : new LinkedHashMap<>();
        if (body.get("wingPhotos") instanceof Map<?, ?> rawPhotos) {
            wingPhotos.clear();
            for (Map.Entry<?, ?> e : rawPhotos.entrySet()) {
                if (e.getKey() != null && e.getValue() != null && !String.valueOf(e.getValue()).isBlank()) {
                    wingPhotos.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                }
            }
        }

        boolean showWing = body.get("showHotelWing") instanceof Boolean b ? b : catalog.showHotelWing();
        List<String> wings = extractStringList(body, "wings", catalog.wings(), true);

        this.catalog = new PropertyCatalog(
            roomTiers,
            wings,
            wingPhotos,
            showWing,
            extractStringList(body, "roomStatuses", catalog.roomStatuses(), false),
            extractStringList(body, "housekeepingStates", catalog.housekeepingStates(), false),
            extractStringList(body, "idTypes", catalog.idTypes(), false),
            extractStringList(body, "loyaltyTiers", catalog.loyaltyTiers(), false),
            extractStringList(body, "bookingSources", catalog.bookingSources(), false),
            extractStringList(body, "paymentMethods", catalog.paymentMethods(), false),
            folioCats,
            extractStringList(body, "attendants", catalog.attendants(), false),
            slabs
        );
        persistState();
        broadcastSnapshot("catalog_updated");
        return this.catalog;
    }

    private List<String> extractStringList(Map<String, Object> body, String key, List<String> fallback, boolean allowEmpty) {
        if (!(body.get(key) instanceof List<?> raw)) return fallback;
        List<String> next = new ArrayList<>();
        for (Object item : raw) {
            if (item != null && !String.valueOf(item).isBlank()) {
                addIfAbsent(next, String.valueOf(item));
            }
        }
        return (next.isEmpty() && !allowEmpty) ? fallback : next;
    }

    public synchronized Reservation createReservation(Map<String, Object> body) {
        String guestName = body.get("guestName") instanceof String s ? s.trim() : "";
        if (guestName.isBlank()) {
            throw new IllegalArgumentException("Guest name is required");
        }
        String rawTier = body.get("roomTier") instanceof String t ? t.trim() : "";
        String roomTier = rawTier.isBlank() ? "Any Available" : rawTier;

        String defaultIdType = catalog.idTypes().isEmpty() ? "" : catalog.idTypes().get(0);
        String idType = body.get("idType") instanceof String idt && !idt.isBlank() ? idt.trim() : defaultIdType;
        String defaultLoyalty = catalog.loyaltyTiers().isEmpty() ? "" : catalog.loyaltyTiers().get(0);
        String loyaltyTier = body.get("loyaltyTier") instanceof String lt && !lt.isBlank() ? lt.trim() : defaultLoyalty;
        String defaultSource = catalog.bookingSources().isEmpty() ? "" : catalog.bookingSources().get(0);
        String source = body.get("source") instanceof String src && !src.isBlank() ? src.trim() : defaultSource;

        addIfAbsent(catalog.idTypes(), idType);
        addIfAbsent(catalog.loyaltyTiers(), loyaltyTier);
        addIfAbsent(catalog.bookingSources(), source);

        int nights = body.get("nights") instanceof Number n && n.intValue() > 0 ? n.intValue() : 1;
        String checkInDate = body.get("checkInDate") instanceof String d && !d.isBlank() ? d.trim() : LocalDate.now().toString();
        String checkOutDate = body.get("checkOutDate") instanceof String d && !d.isBlank()
            ? d.trim()
            : LocalDate.parse(checkInDate).plusDays(nights).toString();

        RoomTierDefinition tierDef = findTierDef(roomTier);
        BigDecimal nightlyRate;
        if (body.get("nightlyRate") instanceof Number rn && rn.doubleValue() > 0) {
            nightlyRate = BigDecimal.valueOf(Math.round(rn.doubleValue()));
        } else if (tierDef != null) {
            nightlyRate = tierDef.defaultRateInr();
        } else {
            nightlyRate = rooms.stream()
                .filter(r -> "Available".equalsIgnoreCase(r.status()))
                .map(Room::nightlyRateInr)
                .findFirst()
                .orElse(BigDecimal.ZERO);
        }

        String requestedRoom = body.get("roomNumber") instanceof String rn && !rn.isBlank() ? rn.trim() : null;
        String code = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        Reservation created = new Reservation(
            UUID.randomUUID().toString(),
            code,
            guestName,
            body.get("guestPhone") instanceof String p ? p.trim() : "",
            body.get("guestEmail") instanceof String e ? e.trim() : "",
            idType,
            body.get("idLast4") instanceof String l4 && !l4.isBlank() ? l4.trim() : null,
            body.get("companyGstin") instanceof String cg && !cg.isBlank() ? cg.trim().toUpperCase() : null,
            loyaltyTier,
            source,
            roomTier,
            requestedRoom,
            checkInDate,
            checkOutDate,
            nights,
            nightlyRate,
            "Auto-Verified",
            true,
            true,
            false,
            null
        );
        reservations.add(0, created);
        persistState();
        broadcastSnapshot("reservation_created_" + code);
        return created;
    }

    public synchronized Reservation autoCheckIn(String reservationId, String preferredRoom) {
        int resIdx = -1;
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).id().equals(reservationId)) {
                resIdx = i;
                break;
            }
        }
        if (resIdx < 0) throw new NoSuchElementException("Reservation not found");
        Reservation res = reservations.get(resIdx);
        if ("Checked-In".equalsIgnoreCase(res.stage())) return res;

        boolean anyTier = res.roomTier() == null || res.roomTier().isBlank() || "Any Available".equalsIgnoreCase(res.roomTier());
        String targetRoom = (preferredRoom != null && !preferredRoom.isBlank()) ? preferredRoom : res.roomNumber();

        Room matched = rooms.stream()
            .filter(r -> (anyTier || r.tier().equalsIgnoreCase(res.roomTier()))
                && (targetRoom == null || targetRoom.isBlank() || r.number().equals(targetRoom))
                && ("Available".equalsIgnoreCase(r.status()) || "Reserved".equalsIgnoreCase(r.status()))
                && ("Inspected".equalsIgnoreCase(r.housekeeping()) || "Clean".equalsIgnoreCase(r.housekeeping())))
            .sorted(Comparator.comparing((Room r) -> !"Inspected".equalsIgnoreCase(r.housekeeping())).thenComparing(Room::floor, Comparator.reverseOrder()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No clean " + (anyTier ? "any-tier" : res.roomTier()) + " room available"));

        String keyCode = "DK-" + matched.number() + "-" + (1000 + new Random().nextInt(9000));
        BigDecimal effectiveRate = (res.nightlyRateInr() != null && res.nightlyRateInr().compareTo(BigDecimal.ZERO) > 0 && !anyTier)
            ? res.nightlyRateInr()
            : matched.nightlyRateInr();

        Reservation checkedIn = new Reservation(
            res.id(), res.confirmationCode(), res.guestName(), res.guestPhone(), res.guestEmail(),
            res.idType(), res.idLast4(), res.companyGstin(), res.loyaltyTier(), res.source(),
            matched.tier(), matched.number(),
            res.checkInDate(), res.checkOutDate(), res.nights(), effectiveRate,
            "Checked-In", true, true, true, keyCode
        );
        reservations.set(resIdx, checkedIn);

        int roomIdx = rooms.indexOf(matched);
        rooms.set(roomIdx, new Room(
            matched.number(), matched.floor(), matched.wing(), matched.tier(),
            matched.nightlyRateInr(), matched.gstRateOverridePct(), matched.maxGuests(), matched.sqm(),
            "Occupied", matched.housekeeping(), matched.assignedAttendant(), checkedIn.id(),
            matched.image(), matched.amenities(), Instant.now()
        ));

        postInitialGstFolio(checkedIn, matched);
        persistState();
        broadcastSnapshot("auto_checkin_" + checkedIn.confirmationCode());
        return checkedIn;
    }

    private void postInitialGstFolio(Reservation res, Room room) {
        boolean alreadyHasRoomCharge = folioItems.stream()
            .anyMatch(f -> f.reservationId().equals(res.id()) && "Room Charge".equalsIgnoreCase(f.category()));
        if (alreadyHasRoomCharge) return;

        BigDecimal roomTotal = res.nightlyRateInr().multiply(BigDecimal.valueOf(res.nights()));
        BigDecimal gstRate = HotelModels.calculateRoomGstRate(res.nightlyRateInr(), gstConfig, room.gstRateOverridePct());
        BigDecimal gstAmount = HotelModels.computeGstAmount(roomTotal, gstRate);
        int gstPct = gstRate.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        Instant now = Instant.now();

        folioItems.add(new FolioItem(
            "fi-" + System.nanoTime() + "-rm", res.id(), "Room Charge",
            res.roomTier() + " Room " + room.number() + " (" + res.nights() + " Nights)",
            "996311", res.nights(), res.nightlyRateInr(), roomTotal, null, now
        ));
        if (gstAmount.compareTo(BigDecimal.ZERO) > 0) {
            folioItems.add(new FolioItem(
                "fi-" + System.nanoTime() + "-gst", res.id(), "CGST / SGST",
                "Room GST " + gstPct + "% (" + (gstPct / 2.0) + "% CGST + " + (gstPct / 2.0) + "% SGST)",
                "996311", 1, gstAmount, gstAmount, null, now
            ));
        }
    }

    public synchronized FolioItem addFolioItem(String reservationId, Map<String, Object> body) {
        boolean exists = reservations.stream().anyMatch(r -> r.id().equals(reservationId));
        if (!exists) throw new NoSuchElementException("Reservation not found: " + reservationId);

        String category = body.get("category") instanceof String c && !c.isBlank() ? c.trim() : "Room Charge";
        String description = body.get("description") instanceof String d && !d.isBlank() ? d.trim() : category;
        int quantity = body.get("quantity") instanceof Number q && q.intValue() > 0 ? q.intValue() : 1;
        BigDecimal unitPrice = body.get("unitPrice") instanceof Number u ? BigDecimal.valueOf(u.doubleValue()) : BigDecimal.ZERO;

        FolioCategoryDefinition catDef = catalog.folioCategories().stream()
            .filter(c -> c.name().equalsIgnoreCase(category))
            .findFirst()
            .orElse(null);

        boolean isCredit = catDef != null ? "credit".equalsIgnoreCase(catDef.type()) : "Payment".equalsIgnoreCase(category);
        String sacCode = body.get("sacCode") instanceof String s && !s.isBlank()
            ? s.trim()
            : (catDef != null ? catDef.sacCode() : null);
        String paymentMethod = body.get("paymentMethod") instanceof String pm && !pm.isBlank() ? pm.trim() : null;

        BigDecimal signedUnit = isCredit ? unitPrice.abs().negate() : unitPrice.abs();
        BigDecimal totalAmount = signedUnit.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);

        FolioItem created = new FolioItem(
            "fi-" + System.nanoTime(),
            reservationId,
            category,
            description,
            sacCode,
            quantity,
            signedUnit,
            totalAmount,
            paymentMethod,
            Instant.now()
        );
        folioItems.add(created);
        persistState();
        broadcastSnapshot("folio_item_" + reservationId);
        return created;
    }

    public synchronized FolioItem settleFolio(String reservationId, String paymentMethod) {
        BigDecimal balance = folioItems.stream()
            .filter(f -> f.reservationId().equals(reservationId))
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (balance.compareTo(BigDecimal.ONE) <= 0) {
            throw new IllegalStateException("Folio already settled");
        }
        String defaultMethod = catalog.paymentMethods().isEmpty() ? "" : catalog.paymentMethods().get(0);
        String chosenMethod = (paymentMethod != null && !paymentMethod.isBlank()) ? paymentMethod.trim() : defaultMethod;
        if (chosenMethod.isBlank()) {
            throw new IllegalArgumentException("Payment method is required when no payment methods are configured");
        }
        addIfAbsent(catalog.paymentMethods(), chosenMethod);

        FolioItem payment = new FolioItem(
            "fi-" + System.nanoTime() + "-pay", reservationId, "Payment",
            "Full Balance Settlement", null, 1, balance.negate(), balance.negate(),
            chosenMethod, Instant.now()
        );
        folioItems.add(payment);
        persistState();
        broadcastSnapshot("folio_settled_" + reservationId);
        return payment;
    }

    public synchronized AuditBaseline captureAuditBaseline(String label) {
        String effectiveLabel = (label != null && !label.isBlank())
            ? label.trim()
            : "Shift Baseline (" + LocalDate.now() + ")";
        this.auditBaseline = buildBaselineSnapshot(effectiveLabel);
        persistState();
        broadcastSnapshot("baseline_captured");
        return this.auditBaseline;
    }

    public synchronized ShiftDiffReport computeShiftDiff() {
        AuditBaseline base = this.auditBaseline != null ? this.auditBaseline : buildBaselineSnapshot("Baseline");

        int baseOcc = (int) base.rooms().stream().filter(r -> "Occupied".equalsIgnoreCase(r.status())).count();
        int liveOcc = (int) rooms.stream().filter(r -> "Occupied".equalsIgnoreCase(r.status())).count();

        BigDecimal baseGross = base.folioItems().stream().map(FolioItem::amountInr).filter(a -> a.compareTo(BigDecimal.ZERO) > 0).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal liveGross = folioItems.stream().map(FolioItem::amountInr).filter(a -> a.compareTo(BigDecimal.ZERO) > 0).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal basePaid = base.folioItems().stream().map(FolioItem::amountInr).filter(a -> a.compareTo(BigDecimal.ZERO) < 0).map(BigDecimal::abs).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal livePaid = folioItems.stream().map(FolioItem::amountInr).filter(a -> a.compareTo(BigDecimal.ZERO) < 0).map(BigDecimal::abs).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal baseBalance = baseGross.subtract(basePaid);
        BigDecimal liveBalance = liveGross.subtract(livePaid);

        Map<String, Room> baseRoomMap = new HashMap<>();
        base.rooms().forEach(r -> baseRoomMap.put(r.number(), r));
        Map<String, Room> liveRoomMap = new HashMap<>();
        rooms.forEach(r -> liveRoomMap.put(r.number(), r));

        List<RoomDiffEntry> roomDiffs = new ArrayList<>();
        for (Room curr : rooms) {
            Room prev = baseRoomMap.get(curr.number());
            if (prev == null) {
                roomDiffs.add(new RoomDiffEntry(curr.number(), curr.tier(), List.of("New Room Created (₹" + curr.nightlyRateInr() + ")"), BigDecimal.ZERO, curr.nightlyRateInr()));
                continue;
            }
            List<String> changes = new ArrayList<>();
            if (!Objects.equals(prev.tier(), curr.tier())) changes.add("Tier: " + prev.tier() + " -> " + curr.tier());
            if (!Objects.equals(prev.status(), curr.status())) changes.add("Status: " + prev.status() + " -> " + curr.status());
            if (!Objects.equals(prev.housekeeping(), curr.housekeeping())) changes.add("HK: " + prev.housekeeping() + " -> " + curr.housekeeping());
            if (prev.nightlyRateInr().compareTo(curr.nightlyRateInr()) != 0) {
                changes.add("Tariff: ₹" + prev.nightlyRateInr() + " -> ₹" + curr.nightlyRateInr());
            }
            if (!Objects.equals(prev.gstRateOverridePct(), curr.gstRateOverridePct())) {
                changes.add("GST Override: " + prev.gstRateOverridePct() + " -> " + curr.gstRateOverridePct());
            }
            if (!changes.isEmpty()) {
                roomDiffs.add(new RoomDiffEntry(curr.number(), curr.tier(), changes, prev.nightlyRateInr(), curr.nightlyRateInr()));
            }
        }
        for (Room prev : base.rooms()) {
            if (!liveRoomMap.containsKey(prev.number())) {
                roomDiffs.add(new RoomDiffEntry(prev.number(), prev.tier(), List.of("Room Removed from Inventory"), prev.nightlyRateInr(), BigDecimal.ZERO));
            }
        }

        Map<String, Reservation> baseResMap = new HashMap<>();
        base.reservations().forEach(r -> baseResMap.put(r.id(), r));
        List<ReservationDiffEntry> reservationDiffs = new ArrayList<>();
        for (Reservation curr : reservations) {
            Reservation prev = baseResMap.get(curr.id());
            if (prev == null) {
                reservationDiffs.add(new ReservationDiffEntry(curr.confirmationCode(), curr.guestName(), "New Booking", curr.roomTier() + " · " + curr.stage()));
                continue;
            }
            List<String> parts = new ArrayList<>();
            if (!Objects.equals(prev.stage(), curr.stage())) parts.add("Stage: " + prev.stage() + " -> " + curr.stage());
            if (!Objects.equals(prev.roomNumber(), curr.roomNumber())) parts.add("Room: " + prev.roomNumber() + " -> " + curr.roomNumber());
            if (!parts.isEmpty()) {
                reservationDiffs.add(new ReservationDiffEntry(curr.confirmationCode(), curr.guestName(), "Updated", String.join(" · ", parts)));
            }
        }

        Set<String> baseFolioIds = new HashSet<>();
        base.folioItems().forEach(f -> baseFolioIds.add(f.id()));
        Map<String, Reservation> currResMap = new HashMap<>();
        reservations.forEach(r -> currResMap.put(r.id(), r));
        List<FolioDiffEntry> folioDiffs = new ArrayList<>();
        for (FolioItem item : folioItems) {
            if (!baseFolioIds.contains(item.id())) {
                Reservation res = currResMap.get(item.reservationId());
                String guest = res != null ? res.guestName() + " (" + res.confirmationCode() + ")" : item.reservationId();
                folioDiffs.add(new FolioDiffEntry("Posted", guest, item.category(), item.description(), item.amountInr()));
            }
        }

        List<String> settingsChanges = new ArrayList<>();
        if (!Objects.equals(base.propertyName(), propertyName)) settingsChanges.add("Property Name updated to " + propertyName);
        if (!Objects.equals(base.propertyGstin(), propertyGstin)) settingsChanges.add("GSTIN updated to " + propertyGstin);
        if (!Objects.equals(base.gstConfig(), gstConfig)) settingsChanges.add("GST Slab rates/thresholds updated");
        if (!Objects.equals(base.catalog(), catalog)) settingsChanges.add("Property Catalog options/categories updated");

        return new ShiftDiffReport(
            base.label(),
            base.capturedAt(),
            liveOcc - baseOcc,
            liveGross.subtract(baseGross),
            livePaid.subtract(basePaid),
            liveBalance.subtract(baseBalance),
            roomDiffs,
            reservationDiffs,
            folioDiffs,
            settingsChanges
        );
    }

    public synchronized CustomerBillDto generateCustomerBill(String reservationId) {
        Reservation res = reservations.stream()
            .filter(r -> r.id().equals(reservationId))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Reservation not found: " + reservationId));

        List<FolioItem> items = folioItems.stream()
            .filter(f -> f.reservationId().equals(reservationId))
            .toList();

        List<FolioItem> charges = items.stream().filter(i -> i.amountInr().compareTo(BigDecimal.ZERO) > 0).toList();
        List<FolioItem> payments = items.stream().filter(i -> i.amountInr().compareTo(BigDecimal.ZERO) < 0).toList();

        BigDecimal totalGst = charges.stream()
            .filter(i -> "CGST / SGST".equalsIgnoreCase(i.category()))
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal grossTotal = charges.stream()
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxableSubtotal = grossTotal.subtract(totalGst).setScale(2, RoundingMode.HALF_UP);
        BigDecimal halfGst = totalGst.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);

        BigDecimal paidTotal = payments.stream()
            .map(FolioItem::amountInr)
            .map(BigDecimal::abs)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal balancePayable = grossTotal.subtract(paidTotal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        boolean settled = balancePayable.compareTo(BigDecimal.valueOf(0.5)) <= 0;

        return new CustomerBillDto(
            "INV-" + res.confirmationCode(),
            LocalDate.now().toString(),
            propertyName,
            propertyGstin,
            propertyAddress,
            res,
            charges,
            payments,
            taxableSubtotal,
            halfGst,
            halfGst,
            totalGst,
            grossTotal,
            paidTotal,
            balancePayable,
            settled,
            HotelModels.amountInIndianWords(grossTotal)
        );
    }
}
