package com.aurelia.hotel.service;

import com.aurelia.hotel.dto.CheckoutRequest;
import com.aurelia.hotel.dto.CheckoutResponse;
import com.aurelia.hotel.model.HotelModels;
import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.model.HotelState;
import com.aurelia.hotel.persistence.HotelStateEntity;
import com.aurelia.hotel.persistence.HotelStateRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.dao.DataAccessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private static final List<PermissionDefinition> PERMISSION_CATALOG = List.of(
        new PermissionDefinition("dashboard.view", "Dashboard", "View property overview and room state."),
        new PermissionDefinition("rooms.view", "Room inventory", "View room inventory and room rack."),
        new PermissionDefinition("rooms.manage", "Manage rooms", "Create, edit, and remove rooms and rates."),
        new PermissionDefinition("reservations.manage", "Manage bookings", "Create bookings and check guests in."),
        new PermissionDefinition("inHouse.manage", "In-house operations", "Extend stays and move checked-in guests."),
        new PermissionDefinition("checkout.manage", "Checkout", "Settle folios and check guests out."),
        new PermissionDefinition("billing.view", "View billing", "View guest folios and bills."),
        new PermissionDefinition("billing.manage", "Manage billing", "Post charges and settle folios."),
        new PermissionDefinition("rates.manage", "Manage rates", "Change property and room tariffs."),
        new PermissionDefinition("settings.manage", "Manage settings", "Edit property settings and catalogs."),
        new PermissionDefinition("housekeeping.manage", "Housekeeping", "Assign rooms and update housekeeping status."),
        new PermissionDefinition("maintenance.view", "View maintenance", "View maintenance tickets and assets."),
        new PermissionDefinition("maintenance.manage", "Manage maintenance", "Create, assign, and complete maintenance tickets."),
        new PermissionDefinition("crm.view", "View guest CRM", "View guest profiles, visits, and loyalty summaries."),
        new PermissionDefinition("crm.manage", "Manage guest CRM", "Edit guest preferences and CRM notes."),
        new PermissionDefinition("reports.view", "View reports", "View operational and audit reports."),
        new PermissionDefinition("audit.view", "View audit log", "Review tracked changes and payment actions."),
        new PermissionDefinition("nightAudit.run", "Run night audit", "Review and record the daily night audit."),
        new PermissionDefinition("administration.manage", "Administration", "Manage users, roles, and permissions.")
    );

    private final HotelStateRepository stateRepository;
    private final ObjectMapper objectMapper;
    String propertyName = "";
    String propertyGstin = "";
    String propertyAddress = "";
    GstConfig gstConfig;
    PropertyCatalog catalog = emptyCatalog();

    final List<Room> rooms = new CopyOnWriteArrayList<>();
    private final List<Reservation> reservations = new CopyOnWriteArrayList<>();
    private final List<FolioItem> folioItems = new CopyOnWriteArrayList<>();
    private final List<MaintenanceAsset> maintenanceAssets = new CopyOnWriteArrayList<>();
    private final List<MaintenanceTicket> maintenanceTickets = new CopyOnWriteArrayList<>();
    private final List<GuestProfile> guestProfiles = new CopyOnWriteArrayList<>();
    private final List<AuditLogEntry> auditLog = new CopyOnWriteArrayList<>();
    private final List<NightAuditRecord> nightAudits = new CopyOnWriteArrayList<>();
    private final List<RoleDefinition> roleDefinitions = new CopyOnWriteArrayList<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private AuditBaseline auditBaseline;
    private final RoomOperationsService roomOperationsService;

    @Autowired
    public HotelOperationsService(
            HotelStateRepository stateRepository,
            ObjectMapper objectMapper,
            RoomOperationsService roomOperationsService) {
        this.stateRepository = stateRepository;
        this.objectMapper = objectMapper;
        this.roomOperationsService = roomOperationsService;
    }

    public HotelOperationsService(HotelStateRepository stateRepository, ObjectMapper objectMapper) {
        this(stateRepository, objectMapper, new RoomOperationsService());
    }

    private static PropertyCatalog emptyCatalog() {
        return new PropertyCatalog(
            new ArrayList<>(), new ArrayList<>(), new LinkedHashMap<>(), false,
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
            new ArrayList<>()
        );
    }

    public List<PermissionDefinition> getPermissionDefinitions() {
        return PERMISSION_CATALOG;
    }

    public synchronized List<RoleDefinition> getRoleDefinitions() {
        if (roleDefinitions.isEmpty()) {
            roleDefinitions.addAll(defaultRoleDefinitions());
            persistState();
        }
        return roleDefinitions.stream()
            .map(role -> new RoleDefinition(role.name(), List.copyOf(role.permissions())))
            .toList();
    }

    public synchronized RoleDefinition updateRolePermissions(String name, List<String> permissions) {
        String roleName = normalizeRole(name);
        if (roleName.equals("ADMIN")) {
            throw new IllegalArgumentException("The Admin role always retains full access");
        }
        getRoleDefinitions();
        if (roleDefinitions.stream().noneMatch(role -> normalizeRole(role.name()).equals(roleName))) {
            throw new NoSuchElementException("Role not found: " + name);
        }
        Set<String> validKeys = PERMISSION_CATALOG.stream()
            .map(PermissionDefinition::key)
            .collect(java.util.stream.Collectors.toSet());
        LinkedHashSet<String> requested = new LinkedHashSet<>(permissions == null ? List.of() : permissions);
        if (!validKeys.containsAll(requested)) {
            throw new IllegalArgumentException("One or more permission keys are invalid");
        }
        for (int i = 0; i < roleDefinitions.size(); i++) {
            RoleDefinition role = roleDefinitions.get(i);
            if (normalizeRole(role.name()).equals(roleName)) {
                RoleDefinition updated = new RoleDefinition(roleName, List.copyOf(requested));
                roleDefinitions.set(i, updated);
                recordAudit("Administration", "Permissions Updated", "Updated permissions for " + roleName, roleName);
                persistState();
                return updated;
            }
        }
        throw new NoSuchElementException("Role not found: " + name);
    }

    public boolean hasRolePermission(String roleName, String permission) {
        String normalizedRole = normalizeRole(roleName);
        if (normalizedRole.equals("ADMIN")) return true;
        return getRoleDefinitions().stream()
            .filter(role -> normalizeRole(role.name()).equals(normalizedRole))
            .anyMatch(role -> role.permissions().contains(permission));
    }

    public List<String> getPermissionsForRole(String roleName) {
        String normalizedRole = normalizeRole(roleName);
        if (normalizedRole.equals("ADMIN")) {
            return PERMISSION_CATALOG.stream().map(PermissionDefinition::key).toList();
        }
        return getRoleDefinitions().stream()
            .filter(role -> normalizeRole(role.name()).equals(normalizedRole))
            .findFirst()
            .map(role -> List.copyOf(role.permissions()))
            .orElse(List.of());
    }

    public boolean isKnownRole(String roleName) {
        String normalized = normalizeRole(roleName);
        return getRoleDefinitions().stream()
            .anyMatch(role -> normalizeRole(role.name()).equals(normalized));
    }

    private String normalizeRole(String roleName) {
        if (roleName == null) return "";
        String normalized = roleName.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("STAFF") ? "MANAGER" : normalized;
    }

    private List<RoleDefinition> defaultRoleDefinitions() {
        List<String> all = PERMISSION_CATALOG.stream()
            .map(PermissionDefinition::key)
            .toList();
        List<String> manager = all.stream()
            .filter(permission -> !permission.equals("administration.manage"))
            .toList();
        return List.of(
            new RoleDefinition("ADMIN", all),
            new RoleDefinition("MANAGER", manager),
            new RoleDefinition("RECEPTION", List.of(
                "dashboard.view", "rooms.view", "reservations.manage", "inHouse.manage",
                "checkout.manage", "billing.view", "billing.manage", "crm.view",
                "crm.manage", "maintenance.view", "reports.view"
            )),
            new RoleDefinition("HOUSEKEEPING", List.of(
                "dashboard.view", "rooms.view", "housekeeping.manage",
                "maintenance.view", "maintenance.manage"
            )),
            new RoleDefinition("ACCOUNTANT", List.of(
                "dashboard.view", "rooms.view", "billing.view", "billing.manage",
                "reports.view", "audit.view", "nightAudit.run"
            ))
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
        maintenanceAssets.clear();
        if (state.maintenanceAssets() != null) maintenanceAssets.addAll(state.maintenanceAssets());
        maintenanceTickets.clear();
        if (state.maintenanceTickets() != null) maintenanceTickets.addAll(state.maintenanceTickets());
        guestProfiles.clear();
        if (state.guestProfiles() != null) guestProfiles.addAll(state.guestProfiles());
        auditLog.clear();
        if (state.auditLog() != null) auditLog.addAll(state.auditLog());
        nightAudits.clear();
        if (state.nightAudits() != null) nightAudits.addAll(state.nightAudits());
        roleDefinitions.clear();
        if (state.roleDefinitions() != null) roleDefinitions.addAll(state.roleDefinitions());
        auditBaseline = state.auditBaseline();
    }

    void persistState() {
        HotelState state = new HotelState(
            propertyName, propertyGstin, propertyAddress, gstConfig, catalog,
            List.copyOf(rooms), List.copyOf(reservations), List.copyOf(folioItems), auditBaseline,
            List.copyOf(maintenanceAssets), List.copyOf(maintenanceTickets),
            List.copyOf(guestProfiles), List.copyOf(auditLog), List.copyOf(nightAudits),
            List.copyOf(roleDefinitions)
        );
        try {
            stateRepository.save(new HotelStateEntity(STATE_ID, objectMapper.writeValueAsString(state)));
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not serialize hotel state for persistence", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Could not persist hotel state", e);
        }
    }

    void recordAudit(String category, String action, String summary, String entityId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication == null || !authentication.isAuthenticated()
            || "anonymousUser".equals(authentication.getName())
            ? "system"
            : authentication.getName();
        auditLog.add(new AuditLogEntry(
            UUID.randomUUID().toString(), Instant.now(), actor, category, action,
            summary, entityId
        ));
    }

    private void addIfAbsent(List<String> list, String value) {
        if (value == null || value.isBlank()) return;
        String trimmed = value.trim();
        boolean exists = list.stream().anyMatch(x -> x.equalsIgnoreCase(trimmed));
        if (!exists) {
            list.add(trimmed);
        }
    }

    void registerDynamicRoomOptions(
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

    RoomTierDefinition findTierDef(String tierName) {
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

    void broadcastSnapshot(String reason) {
        PropertySnapshot snapshot = getSnapshot();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("state_update").data(Map.of("reason", reason, "snapshot", snapshot)));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }

    public Room createRoom(Map<String, Object> body) {
        return roomOperationsService.createRoom(this, body);
    }

    public Map<String, Object> deleteRoom(String roomNumber) {
        return roomOperationsService.deleteRoom(this, roomNumber);
    }

    public Room updateRoom(String roomNumber, Map<String, Object> body) {
        return roomOperationsService.updateRoom(this, roomNumber, body);
    }

    public Map<String, Object> bulkUpdateTierRate(Map<String, Object> body) {
        return roomOperationsService.bulkUpdateTierRate(this, body);
    }

    public synchronized Map<String, Object> updatePropertySettings(Map<String, Object> body) {
        GstConfig previousGstConfig = gstConfig;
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
        if (!Objects.equals(previousGstConfig, gstConfig)) {
            recordAudit("Rate Changes", "Tax Rates Updated", "Updated property GST rates", "property");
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
        List<RoomTierDefinition> previousRoomTiers = catalog.roomTiers();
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
        if (hasTierRateChanges(previousRoomTiers, roomTiers)) {
            recordAudit("Rate Changes", "Room Tier Rates Updated", "Updated room tier tariff rates", "room-tiers");
        }
        persistState();
        broadcastSnapshot("catalog_updated");
        return this.catalog;
    }

    private boolean hasTierRateChanges(
            List<RoomTierDefinition> previous,
            List<RoomTierDefinition> current) {
        Map<String, RoomTierDefinition> previousByName = new HashMap<>();
        for (RoomTierDefinition tier : previous) {
            previousByName.put(tier.name().toLowerCase(Locale.ROOT), tier);
        }
        if (previous.size() != current.size()) return true;
        for (RoomTierDefinition tier : current) {
            RoomTierDefinition old = previousByName.get(tier.name().toLowerCase(Locale.ROOT));
            if (old == null
                    || old.defaultRateInr().compareTo(tier.defaultRateInr()) != 0
                    || old.rackRateInr().compareTo(tier.rackRateInr()) != 0) {
                return true;
            }
        }
        return false;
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
        Room roomToReserve = null;
        if (requestedRoom != null) {
            roomToReserve = rooms.stream()
                .filter(r -> r.number().equalsIgnoreCase(requestedRoom))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Room not found: " + requestedRoom));
            if (roomToReserve.currentReservationId() != null
                || !"Available".equalsIgnoreCase(roomToReserve.status())) {
                throw new IllegalStateException(
                    "Room " + roomToReserve.number() + " is unavailable or already assigned"
                );
            }
            if (!"Any Available".equalsIgnoreCase(roomTier)
                && !roomToReserve.tier().equalsIgnoreCase(roomTier)) {
                throw new IllegalStateException(
                    "Room " + roomToReserve.number() + " does not match the requested room type"
                );
            }
        }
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
            roomToReserve != null ? roomToReserve.number() : null,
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
        ensureGuestProfile(created);
        if (roomToReserve != null) {
            int roomIdx = rooms.indexOf(roomToReserve);
            rooms.set(roomIdx, new Room(
                roomToReserve.number(), roomToReserve.floor(), roomToReserve.wing(),
                roomToReserve.tier(), roomToReserve.nightlyRateInr(),
                roomToReserve.gstRateOverridePct(), roomToReserve.maxGuests(),
                roomToReserve.sqm(), "Reserved", roomToReserve.housekeeping(),
                roomToReserve.assignedAttendant(), created.id(), roomToReserve.image(),
                roomToReserve.amenities(), Instant.now()
            ));
            recordAudit("Room Updates", "Room Reserved", "Reserved room " + roomToReserve.number(), roomToReserve.number());
        }
        recordAudit("Booking Changes", "Booking Created", "Created booking " + code + " for " + guestName, created.id());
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
        if (res.roomNumber() != null && preferredRoom != null && !preferredRoom.isBlank()
            && !res.roomNumber().equalsIgnoreCase(preferredRoom.trim())) {
            throw new IllegalStateException(
                "Reservation " + res.confirmationCode() + " is already assigned to room " + res.roomNumber()
            );
        }
        String targetRoom = res.roomNumber() != null
            ? res.roomNumber()
            : ((preferredRoom != null && !preferredRoom.isBlank()) ? preferredRoom.trim() : null);

        Room matched = rooms.stream()
            .filter(r -> (anyTier || r.tier().equalsIgnoreCase(res.roomTier()))
                && (targetRoom == null || r.number().equalsIgnoreCase(targetRoom))
                && ((r.currentReservationId() == null
                        && "Available".equalsIgnoreCase(r.status()))
                    || (res.id().equals(r.currentReservationId())
                        && ("Available".equalsIgnoreCase(r.status())
                            || "Reserved".equalsIgnoreCase(r.status()))))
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
        recordAudit("Booking Changes", "Guest Checked In", "Checked in " + checkedIn.guestName() + " to room " + matched.number(), checkedIn.id());
        recordAudit("Room Updates", "Room Occupied", "Assigned room " + matched.number() + " to " + checkedIn.guestName(), matched.number());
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
        recordAudit("Payment Actions", "Initial Room Charge Posted", "Posted room charge and GST for " + res.guestName(), res.id());
    }

    public synchronized Reservation extendStay(String reservationId, int additionalNights) {
        if (additionalNights <= 0) {
            throw new IllegalArgumentException("Additional nights must be positive");
        }

        int reservationIndex = findReservationIndex(reservationId);
        Reservation reservation = reservations.get(reservationIndex);
        requireCheckedIn(reservation);
        LocalDate extendedCheckout = LocalDate.parse(reservation.checkOutDate())
            .plusDays(additionalNights);
        int extendedNights = Math.addExact(reservation.nights(), additionalNights);
        Room room = rooms.stream()
            .filter(candidate -> candidate.number().equalsIgnoreCase(reservation.roomNumber()))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Assigned room not found"));

        Reservation extended = new Reservation(
            reservation.id(), reservation.confirmationCode(), reservation.guestName(),
            reservation.guestPhone(), reservation.guestEmail(), reservation.idType(),
            reservation.idLast4(), reservation.companyGstin(), reservation.loyaltyTier(),
            reservation.source(), reservation.roomTier(), reservation.roomNumber(),
            reservation.checkInDate(), extendedCheckout.toString(), extendedNights,
            reservation.nightlyRateInr(), reservation.stage(), reservation.idVerified(),
            reservation.cardOrUpiPreAuth(), reservation.digitalKeyIssued(),
            reservation.digitalKeyCode()
        );

        BigDecimal roomCharge = reservation.nightlyRateInr()
            .multiply(BigDecimal.valueOf(additionalNights))
            .setScale(2, RoundingMode.HALF_UP);
        Instant now = Instant.now();
        folioItems.add(new FolioItem(
            "fi-" + System.nanoTime() + "-extension", reservationId, "Room Charge",
            "Extended stay: Room " + room.number() + " (" + additionalNights + " Nights)",
            "996311", additionalNights, reservation.nightlyRateInr(), roomCharge, null, now
        ));

        BigDecimal gstRate = HotelModels.calculateRoomGstRate(
            reservation.nightlyRateInr(), gstConfig, room.gstRateOverridePct()
        );
        BigDecimal gstAmount = HotelModels.computeGstAmount(roomCharge, gstRate);
        if (gstAmount.compareTo(BigDecimal.ZERO) > 0) {
            int gstPct = gstRate.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
            folioItems.add(new FolioItem(
                "fi-" + System.nanoTime() + "-extension-gst", reservationId,
                "CGST / SGST",
                "Extended stay room GST " + gstPct + "%",
                "996311", 1, gstAmount, gstAmount, null, now
            ));
        }

        reservations.set(reservationIndex, extended);
        recordAudit("Booking Changes", "Stay Extended", "Extended stay by " + additionalNights + " night(s)", reservationId);
        persistState();
        broadcastSnapshot("stay_extended_" + extended.confirmationCode());
        return extended;
    }

    public synchronized Reservation moveReservation(String reservationId, String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Destination room number is required");
        }
        String destinationRoomNumber = roomNumber.trim();
        int reservationIndex = findReservationIndex(reservationId);
        Reservation reservation = reservations.get(reservationIndex);
        requireCheckedIn(reservation);
        if (destinationRoomNumber.equalsIgnoreCase(reservation.roomNumber())) {
            throw new IllegalArgumentException(
                "Guest is already assigned to room " + destinationRoomNumber
            );
        }

        int sourceIndex = -1;
        int destinationIndex = -1;
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            if (room.number().equalsIgnoreCase(reservation.roomNumber())) sourceIndex = i;
            if (room.number().equalsIgnoreCase(destinationRoomNumber)) destinationIndex = i;
        }
        if (sourceIndex < 0) {
            throw new NoSuchElementException("Currently assigned room not found");
        }
        if (destinationIndex < 0) {
            throw new NoSuchElementException("Destination room not found: " + destinationRoomNumber);
        }

        Room source = rooms.get(sourceIndex);
        Room destination = rooms.get(destinationIndex);
        if (!reservationId.equals(source.currentReservationId())) {
            throw new IllegalStateException("Reservation is not linked to its current room");
        }
        if (destination.currentReservationId() != null
                || !"Available".equalsIgnoreCase(destination.status())) {
            throw new IllegalStateException("Destination room is not available");
        }
        if (!"Clean".equalsIgnoreCase(destination.housekeeping())
                && !"Inspected".equalsIgnoreCase(destination.housekeeping())) {
            throw new IllegalStateException("Destination room is not clean and ready");
        }

        Instant now = Instant.now();
        rooms.set(sourceIndex, new Room(
            source.number(), source.floor(), source.wing(), source.tier(),
            source.nightlyRateInr(), source.gstRateOverridePct(), source.maxGuests(),
            source.sqm(), "Available", "Dirty", source.assignedAttendant(), null,
            source.image(), source.amenities(), now
        ));
        rooms.set(destinationIndex, new Room(
            destination.number(), destination.floor(), destination.wing(),
            destination.tier(), destination.nightlyRateInr(),
            destination.gstRateOverridePct(), destination.maxGuests(),
            destination.sqm(), "Occupied", destination.housekeeping(),
            destination.assignedAttendant(), reservationId, destination.image(),
            destination.amenities(), now
        ));
        Reservation moved = new Reservation(
            reservation.id(), reservation.confirmationCode(), reservation.guestName(),
            reservation.guestPhone(), reservation.guestEmail(), reservation.idType(),
            reservation.idLast4(), reservation.companyGstin(), reservation.loyaltyTier(),
            reservation.source(), destination.tier(), destination.number(),
            reservation.checkInDate(), reservation.checkOutDate(), reservation.nights(),
            reservation.nightlyRateInr(), reservation.stage(), reservation.idVerified(),
            reservation.cardOrUpiPreAuth(), reservation.digitalKeyIssued(),
            reservation.digitalKeyCode()
        );
        reservations.set(reservationIndex, moved);
        recordAudit("Booking Changes", "Room Move", "Moved guest to room " + destination.number(), reservationId);
        recordAudit("Room Updates", "Room Move", "Moved room assignment from " + source.number() + " to " + destination.number(), reservationId);
        persistState();
        broadcastSnapshot("room_moved_" + moved.confirmationCode());
        return moved;
    }

    private int findReservationIndex(String reservationId) {
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).id().equals(reservationId)) return i;
        }
        throw new NoSuchElementException("Reservation not found: " + reservationId);
    }

    private void requireCheckedIn(Reservation reservation) {
        if (!"Checked-In".equalsIgnoreCase(reservation.stage())) {
            throw new IllegalStateException("Operation requires a checked-in guest");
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
        recordAudit(
            "Payment Actions",
            isCredit ? "Payment Posted" : "Charge Posted",
            description + " · " + totalAmount,
            reservationId
        );
        persistState();
        broadcastSnapshot("folio_item_" + reservationId);
        return created;
    }

    public synchronized FolioItem settleFolio(String reservationId, String paymentMethod) {
        BigDecimal balance = folioItems.stream()
            .filter(f -> f.reservationId().equals(reservationId))
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (balance.compareTo(BigDecimal.valueOf(0.5)) <= 0) {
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
        recordAudit("Payment Actions", "Folio Settled", "Settled folio using " + chosenMethod, reservationId);
        persistState();
        broadcastSnapshot("folio_settled_" + reservationId);
        return payment;
    }

    public synchronized List<MaintenanceAsset> getMaintenanceAssets() {
        return maintenanceAssets.stream()
            .sorted(Comparator.comparing(MaintenanceAsset::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public synchronized MaintenanceAsset createMaintenanceAsset(Map<String, Object> body) {
        String name = requiredText(body, "name");
        String category = optionalText(body, "category", "General");
        String roomNumber = optionalText(body, "roomNumber", null);
        if (roomNumber != null && rooms.stream().noneMatch(room -> room.number().equalsIgnoreCase(roomNumber))) {
            throw new NoSuchElementException("Room not found: " + roomNumber);
        }
        Instant now = Instant.now();
        MaintenanceAsset asset = new MaintenanceAsset(
            UUID.randomUUID().toString(), name, category, roomNumber,
            optionalText(body, "status", "Active"),
            optionalText(body, "notes", ""), now, now
        );
        maintenanceAssets.add(asset);
        recordAudit("Maintenance", "Asset Created", "Created asset " + name, asset.id());
        persistState();
        return asset;
    }

    public synchronized MaintenanceAsset updateMaintenanceAsset(String assetId, Map<String, Object> body) {
        int index = findMaintenanceAssetIndex(assetId);
        MaintenanceAsset current = maintenanceAssets.get(index);
        String nextRoom = body.containsKey("roomNumber")
            ? optionalText(body, "roomNumber", null)
            : current.roomNumber();
        if (nextRoom != null && rooms.stream().noneMatch(room -> room.number().equalsIgnoreCase(nextRoom))) {
            throw new NoSuchElementException("Room not found: " + nextRoom);
        }
        MaintenanceAsset updated = new MaintenanceAsset(
            current.id(),
            optionalText(body, "name", current.name()),
            optionalText(body, "category", current.category()),
            nextRoom,
            optionalText(body, "status", current.status()),
            optionalText(body, "notes", current.notes()),
            current.createdAt(),
            Instant.now()
        );
        maintenanceAssets.set(index, updated);
        recordAudit("Maintenance", "Asset Updated", "Updated asset " + updated.name(), assetId);
        persistState();
        return updated;
    }

    public synchronized List<MaintenanceTicket> getMaintenanceTickets() {
        return maintenanceTickets.stream()
            .sorted(Comparator.comparing(MaintenanceTicket::openedAt).reversed())
            .toList();
    }

    public synchronized MaintenanceTicket createMaintenanceTicket(Map<String, Object> body) {
        String title = requiredText(body, "title");
        String roomNumber = optionalText(body, "roomNumber", null);
        if (roomNumber != null && rooms.stream().noneMatch(room -> room.number().equalsIgnoreCase(roomNumber))) {
            throw new NoSuchElementException("Room not found: " + roomNumber);
        }
        String assetId = optionalText(body, "assetId", null);
        MaintenanceAsset asset = assetId == null ? null : maintenanceAssets.get(findMaintenanceAssetIndex(assetId));
        String assignedTo = optionalText(body, "assignedTo", null);
        Instant now = Instant.now();
        MaintenanceTicket ticket = new MaintenanceTicket(
            UUID.randomUUID().toString(), roomNumber, assetId,
            asset == null ? optionalText(body, "assetName", null) : asset.name(),
            title, optionalText(body, "description", ""),
            normalizePriority(optionalText(body, "priority", "Normal")),
            assignedTo == null ? "Open" : "Assigned", assignedTo, now, null
        );
        maintenanceTickets.add(ticket);
        recordAudit("Maintenance", "Ticket Opened", "Opened maintenance ticket: " + title, ticket.id());
        persistState();
        return ticket;
    }

    public synchronized MaintenanceTicket updateMaintenanceTicket(String ticketId, Map<String, Object> body) {
        int index = findMaintenanceTicketIndex(ticketId);
        MaintenanceTicket current = maintenanceTickets.get(index);
        String assignedTo = body.containsKey("assignedTo")
            ? optionalText(body, "assignedTo", null)
            : current.assignedTo();
        String status = optionalText(body, "status", current.status());
        if (body.containsKey("assignedTo") && assignedTo != null && "Open".equalsIgnoreCase(status)) {
            status = "Assigned";
        }
        if (!"Open".equalsIgnoreCase(status)
                && !"Assigned".equalsIgnoreCase(status)
                && !"Completed".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("Ticket status must be Open, Assigned, or Completed");
        }
        Instant completedAt = "Completed".equalsIgnoreCase(status)
            ? (current.completedAt() == null ? Instant.now() : current.completedAt())
            : null;
        MaintenanceTicket updated = new MaintenanceTicket(
            current.id(), current.roomNumber(), current.assetId(), current.assetName(),
            current.title(), current.description(),
            normalizePriority(optionalText(body, "priority", current.priority())),
            status, assignedTo, current.openedAt(), completedAt
        );
        maintenanceTickets.set(index, updated);
        recordAudit("Maintenance", "Ticket Updated", "Updated ticket: " + updated.title() + " (" + status + ")", ticketId);
        persistState();
        return updated;
    }

    private int findMaintenanceAssetIndex(String assetId) {
        for (int i = 0; i < maintenanceAssets.size(); i++) {
            if (maintenanceAssets.get(i).id().equals(assetId)) return i;
        }
        throw new NoSuchElementException("Maintenance asset not found: " + assetId);
    }

    private int findMaintenanceTicketIndex(String ticketId) {
        for (int i = 0; i < maintenanceTickets.size(); i++) {
            if (maintenanceTickets.get(i).id().equals(ticketId)) return i;
        }
        throw new NoSuchElementException("Maintenance ticket not found: " + ticketId);
    }

    private String requiredText(Map<String, Object> body, String key) {
        String value = body.get(key) == null ? "" : String.valueOf(body.get(key)).trim();
        if (value.isBlank()) throw new IllegalArgumentException(key + " is required");
        return value;
    }

    private String optionalText(Map<String, Object> body, String key, String fallback) {
        if (!body.containsKey(key)) return fallback;
        Object raw = body.get(key);
        if (raw == null) return null;
        String value = String.valueOf(raw).trim();
        return value.isEmpty() ? null : value;
    }

    private String normalizePriority(String value) {
        for (String priority : List.of("Low", "Normal", "High", "Urgent")) {
            if (priority.equalsIgnoreCase(value)) return priority;
        }
        throw new IllegalArgumentException("Priority must be Low, Normal, High, or Urgent");
    }

    public synchronized List<GuestCrmRecord> getGuestCrmRecords() {
        int previousCount = guestProfiles.size();
        for (Reservation reservation : reservations) {
            ensureGuestProfile(reservation);
        }
        if (guestProfiles.size() != previousCount) persistState();

        List<GuestCrmRecord> records = new ArrayList<>();
        for (GuestProfile profile : guestProfiles) {
            List<Reservation> visits = reservations.stream()
                .filter(reservation -> guestIdentityKey(reservation).equals(profile.identityKey()))
                .sorted(Comparator.comparing(Reservation::checkInDate).reversed())
                .toList();
            Set<String> visitIds = visits.stream().map(Reservation::id).collect(java.util.stream.Collectors.toSet());
            int totalNights = visits.stream().mapToInt(Reservation::nights).sum();
            BigDecimal totalSpend = folioItems.stream()
                .filter(item -> visitIds.contains(item.reservationId()))
                .map(FolioItem::amountInr)
                .filter(amount -> amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            records.add(new GuestCrmRecord(profile, visits, totalNights, totalSpend));
        }
        return records.stream()
            .sorted(Comparator.comparing(record -> record.profile().guestName(), String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public synchronized GuestProfile updateGuestProfile(String profileId, Map<String, Object> body) {
        int index = -1;
        for (int i = 0; i < guestProfiles.size(); i++) {
            if (guestProfiles.get(i).id().equals(profileId)) {
                index = i;
                break;
            }
        }
        if (index < 0) throw new NoSuchElementException("Guest profile not found: " + profileId);
        GuestProfile current = guestProfiles.get(index);
        List<String> preferences = current.preferences();
        if (body.get("preferences") instanceof List<?> rawPreferences) {
            preferences = rawPreferences.stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();
        }
        GuestProfile updated = new GuestProfile(
            current.id(), current.identityKey(),
            optionalText(body, "guestName", current.guestName()),
            optionalText(body, "guestPhone", current.guestPhone()),
            optionalText(body, "guestEmail", current.guestEmail()),
            optionalText(body, "loyaltyTier", current.loyaltyTier()),
            preferences,
            optionalText(body, "notes", current.notes()),
            current.createdAt(), Instant.now()
        );
        if (updated.guestName() == null || updated.guestName().isBlank()) {
            throw new IllegalArgumentException("Guest name is required");
        }
        guestProfiles.set(index, updated);
        recordAudit("Guest CRM", "Profile Updated", "Updated profile for " + updated.guestName(), profileId);
        persistState();
        return updated;
    }

    private GuestProfile ensureGuestProfile(Reservation reservation) {
        String identityKey = guestIdentityKey(reservation);
        for (GuestProfile profile : guestProfiles) {
            if (profile.identityKey().equals(identityKey)) return profile;
        }
        Instant now = Instant.now();
        GuestProfile profile = new GuestProfile(
            UUID.randomUUID().toString(), identityKey, reservation.guestName(),
            reservation.guestPhone(), reservation.guestEmail(), reservation.loyaltyTier(),
            List.of(), "", now, now
        );
        guestProfiles.add(profile);
        return profile;
    }

    private String guestIdentityKey(Reservation reservation) {
        if (reservation.guestEmail() != null && !reservation.guestEmail().isBlank()) {
            return "email:" + reservation.guestEmail().trim().toLowerCase(Locale.ROOT);
        }
        String phone = reservation.guestPhone() == null
            ? ""
            : reservation.guestPhone().replaceAll("[^0-9]", "");
        if (!phone.isBlank()) return "phone:" + phone;
        return "name:" + reservation.guestName().trim().toLowerCase(Locale.ROOT);
    }

    public synchronized List<AuditLogEntry> getAuditLog() {
        return auditLog.stream()
            .sorted(Comparator.comparing(AuditLogEntry::timestamp).reversed())
            .toList();
    }

    public synchronized List<NightAuditRecord> getNightAudits() {
        return nightAudits.stream()
            .sorted(Comparator.comparing(NightAuditRecord::runAt).reversed())
            .toList();
    }

    public synchronized NightAuditRecord runNightAudit(LocalDate businessDate) {
        LocalDate auditDate = businessDate == null ? LocalDate.now() : businessDate;
        String date = auditDate.toString();
        int arrivals = (int) reservations.stream()
            .filter(reservation -> date.equals(reservation.checkInDate()))
            .filter(reservation -> !"Checked-Out".equalsIgnoreCase(reservation.stage()))
            .count();
        int departures = (int) reservations.stream()
            .filter(reservation -> date.equals(reservation.checkOutDate()))
            .filter(reservation -> "Checked-In".equalsIgnoreCase(reservation.stage()))
            .count();
        int inHouse = (int) reservations.stream()
            .filter(reservation -> "Checked-In".equalsIgnoreCase(reservation.stage()))
            .count();
        int dirtyRooms = (int) rooms.stream()
            .filter(room -> "Dirty".equalsIgnoreCase(room.housekeeping())
                || "Turnover".equalsIgnoreCase(room.status()))
            .count();
        int openTickets = (int) maintenanceTickets.stream()
            .filter(ticket -> !"Completed".equalsIgnoreCase(ticket.status()))
            .count();
        Set<String> activeReservationIds = reservations.stream()
            .filter(reservation -> "Checked-In".equalsIgnoreCase(reservation.stage()))
            .map(Reservation::id)
            .collect(java.util.stream.Collectors.toSet());
        BigDecimal outstanding = folioItems.stream()
            .filter(item -> activeReservationIds.contains(item.reservationId()))
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .max(BigDecimal.ZERO);

        NightAuditRecord record = new NightAuditRecord(
            UUID.randomUUID().toString(), auditDate, Instant.now(), currentActor(),
            arrivals, departures, inHouse, dirtyRooms, openTickets, outstanding
        );
        nightAudits.add(record);
        recordAudit("Night Audit", "Audit Run", "Night audit completed for " + date, record.id());
        persistState();
        broadcastSnapshot("night_audit_" + date);
        return record;
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())
            ? "system"
            : authentication.getName();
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

    public synchronized CheckoutResponse completeCheckout(
            String reservationId,
            CheckoutRequest request) {

        int reservationIndex = -1;

        for (int i = 0; i < reservations.size(); i++) {

            if (reservations.get(i)
                    .id()
                    .equals(reservationId)) {

                reservationIndex = i;
                break;
            }
        }

        if (reservationIndex < 0) {

            throw new NoSuchElementException(
                    "Reservation not found");
        }

        Reservation reservation =
                reservations.get(reservationIndex);

        CustomerBillDto bill =
                generateCustomerBill(
                        reservationId);

        if (!bill.settled()) {

            throw new IllegalStateException(
                    "Outstanding balance ₹"
                            + bill.balancePayableInr());
        }

        String checkedOutAt = Instant.now().toString();
        Reservation updatedReservation =
                new Reservation(

                        reservation.id(),
                        reservation.confirmationCode(),
                        reservation.guestName(),
                        reservation.guestPhone(),
                        reservation.guestEmail(),
                        reservation.idType(),
                        reservation.idLast4(),
                        reservation.companyGstin(),
                        reservation.loyaltyTier(),
                        reservation.source(),
                        reservation.roomTier(),
                        reservation.roomNumber(),
                        reservation.checkInDate(),
                        reservation.checkOutDate(),
                        reservation.nights(),
                        reservation.nightlyRateInr(),

                        "Checked-Out",
                        reservation.idVerified(),
                        reservation.cardOrUpiPreAuth(),
                        request.isDisableDigitalKey()
                                ? false
                                : reservation.digitalKeyIssued(),
                        request.isDisableDigitalKey()
                                ? null
                                : reservation.digitalKeyCode()
                );

        reservations.set(
                reservationIndex,
                updatedReservation);

        if (request.isReleaseRoom()) {

            for (int i = 0; i < rooms.size(); i++) {

                Room room = rooms.get(i);

                if (room.number()
                        .equals(
                                reservation.roomNumber())) {

                    rooms.set(
                            i,
                            new Room(
                                    room.number(),
                                    room.floor(),
                                    room.wing(),
                                    room.tier(),
                                    room.nightlyRateInr(),
                                    room.gstRateOverridePct(),
                                    room.maxGuests(),
                                    room.sqm(),

                                    "Available",

                                    request.isMarkRoomDirty() || request.isCreateHousekeepingTask()
                                            ? "Dirty"
                                            : room.housekeeping(),

                                    room.assignedAttendant(),

                                    null,

                                    room.image(),
                                    room.amenities(),

                                    Instant.now()
                            )
                    );

                    break;
                }
            }
            recordAudit("Room Updates", "Room Released", "Released room " + reservation.roomNumber(), reservation.roomNumber());
        }

        recordAudit("Booking Changes", "Guest Checked Out", "Checked out " + reservation.guestName(), reservationId);
        persistState();
        broadcastSnapshot("guest_checkout");

        return CheckoutResponse.builder()
                .success(true)
                .reservationId(reservationId)
                .roomNumber(reservation.roomNumber())
                .guestName(reservation.guestName())
                .checkedOutAt(checkedOutAt)
                .message("Guest checked out successfully")
                .build();
    }
}
