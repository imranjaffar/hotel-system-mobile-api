package com.aurelia.hotel.service;

import com.aurelia.hotel.dto.CheckoutRequest;
import com.aurelia.hotel.dto.CheckoutResponse;
import com.aurelia.hotel.model.HotelModels;
import com.aurelia.hotel.model.HotelModels.*;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional
public class HotelOperationsService {

    private static final SecureRandom KEY_RANDOM = new SecureRandom();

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
        new PermissionDefinition("administration.manage", "Administration", "Manage users, roles, and permissions."),
            new PermissionDefinition(
                    "nightAudit.view",
                    "View night audits",
                    "Review completed night audit records."
            ),
            new PermissionDefinition(
                    "reservations.view",
                    "View reservations",
                    "View guest reservations and booking information."
            )
    );

    private final HotelTypedPersistenceService persistence;
    private final List<SseEmitter> emitters = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final RoomOperationsService roomOperationsService;

    @Autowired
    public HotelOperationsService(HotelTypedPersistenceService persistence, RoomOperationsService roomOperationsService) {
        this.persistence = persistence;
        this.roomOperationsService = roomOperationsService;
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

    public List<RoleDefinition> getRoleDefinitions() {
        List<RoleDefinition> roles = persistence.readRoles();
        if (roles.isEmpty()) {
            roles = defaultRoleDefinitions();
            persistence.saveRoles(roles);
        }
        return roles.stream()
            .map(role -> new RoleDefinition(role.name(), List.copyOf(role.permissions())))
            .toList();
    }

    public RoleDefinition updateRolePermissions(String name, List<String> permissions) {
        String roleName = normalizeRole(name);
        if (roleName.equals("ADMIN")) {
            throw new IllegalArgumentException("The Admin role always retains full access");
        }
        List<RoleDefinition> roles = new ArrayList<>(getRoleDefinitions());
        if (roles.stream().noneMatch(role -> normalizeRole(role.name()).equals(roleName))) {
            throw new NoSuchElementException("Role not found: " + name);
        }
        Set<String> validKeys = PERMISSION_CATALOG.stream()
            .map(PermissionDefinition::key)
            .collect(java.util.stream.Collectors.toSet());
        LinkedHashSet<String> requested = new LinkedHashSet<>(permissions == null ? List.of() : permissions);
        if (!validKeys.containsAll(requested)) {
            throw new IllegalArgumentException("One or more permission keys are invalid");
        }
        for (int i = 0; i < roles.size(); i++) {
            RoleDefinition role = roles.get(i);
            if (normalizeRole(role.name()).equals(roleName)) {
                RoleDefinition updated = new RoleDefinition(roleName, List.copyOf(requested));
                roles.set(i, updated);
                recordAudit("Administration", "Permissions Updated", "Updated permissions for " + roleName, roleName);
                persistence.saveRoles(roles);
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
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }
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
                "crm.manage", "maintenance.view", "reports.view","reservations.view"
            )),
            new RoleDefinition("HOUSEKEEPING", List.of(
                "dashboard.view", "rooms.view", "housekeeping.manage",
                "maintenance.view", "maintenance.manage"
            )),
            new RoleDefinition("ACCOUNTANT", List.of(
                "dashboard.view", "rooms.view", "billing.view", "billing.manage",
                "reports.view", "audit.view", "nightAudit.run","nightAudit.view"
            ))
        );
    }

    @PostConstruct
    public void initializePersistence() {
        if (persistence != null) {
            persistence.migrateLegacySnapshotOnce();
            if (persistence.readRoles().isEmpty()) {
                persistence.saveRoles(defaultRoleDefinitions());
            }
        }
    }

    private AuditBaseline getAuditBaseline() {
        return persistence.readAuditBaseline();
    }

    private void setAuditBaseline(AuditBaseline baseline) {
        persistence.saveAuditBaseline(baseline);
    }

    PropertyCatalog readCatalog() {
        PropertyCatalog loaded = persistence.readPropertyCatalog();
        return loaded != null ? loaded : emptyCatalog();
    }

    GstConfig readGstConfig() {
        return persistence.readGstConfig();
    }

    String readPropertyName() {
        var settings = persistence.readSettings();
        return settings == null || settings.getPropertyName() == null ? "" : settings.getPropertyName();
    }

    String readPropertyGstin() {
        var settings = persistence.readSettings();
        return settings == null || settings.getPropertyGstin() == null ? "" : settings.getPropertyGstin();
    }

    String readPropertyAddress() {
        var settings = persistence.readSettings();
        return settings == null || settings.getPropertyAddress() == null ? "" : settings.getPropertyAddress();
    }

    void recordAudit(String category, String action, String summary, String entityId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication == null || !authentication.isAuthenticated()
            || "anonymousUser".equals(authentication.getName())
            ? "system"
            : authentication.getName();
        AuditLogEntry entry = new AuditLogEntry(
            UUID.randomUUID().toString(), Instant.now(), actor, category, action,
            summary, entityId
        );
        if (persistence != null) persistence.recordAudit(entry);
    }

    HotelTypedPersistenceService persistence() {
        return persistence;
    }

    void persistCatalog(PropertyCatalog catalog) {
        persistence.savePropertyCatalog(catalog);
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
        PropertyCatalog catalog,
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

    RoomTierDefinition findTierDef(PropertyCatalog catalog, String tierName) {
        if (tierName == null || tierName.isBlank()) return null;
        return catalog.roomTiers().stream()
            .filter(t -> t.name().equalsIgnoreCase(tierName.trim()))
            .findFirst()
            .orElse(null);
    }

    private AuditBaseline buildBaselineSnapshot(String label) {
        var settings = persistence.readSettings();
        String name = settings == null || settings.getPropertyName() == null ? "" : settings.getPropertyName();
        String gstin = settings == null || settings.getPropertyGstin() == null ? "" : settings.getPropertyGstin();
        return new AuditBaseline(
                Instant.now(),
                label,
                name,
                gstin,
                readGstConfig(),
                copyCatalog(readCatalog()),
                persistence.findAllRooms(),
                persistence.findAllReservations(),
                persistence.findAllFolioItems()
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

    @Transactional(readOnly = true)
    public PropertySnapshot getSnapshot() {
        var settings = persistence.readSettings();
        String name = settings == null || settings.getPropertyName() == null ? "" : settings.getPropertyName();
        String gstin = settings == null || settings.getPropertyGstin() == null ? "" : settings.getPropertyGstin();
        String address = settings == null || settings.getPropertyAddress() == null ? "" : settings.getPropertyAddress();
        return new PropertySnapshot(
                name,
                gstin,
                address,
                readGstConfig(),
                copyCatalog(readCatalog()),
                "INR",
                persistence.findAllRooms(),
                persistence.findAllReservations(),
                persistence.findAllFolioItems(),
                persistence.readAuditBaseline(),
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public PropertySummary getSummary() {
        var settings = persistence.readSettings();
        String name = settings == null || settings.getPropertyName() == null ? "" : settings.getPropertyName();
        String gstin = settings == null || settings.getPropertyGstin() == null ? "" : settings.getPropertyGstin();
        String address = settings == null || settings.getPropertyAddress() == null ? "" : settings.getPropertyAddress();
        return new PropertySummary(
                name,
                gstin,
                address,
                readGstConfig(),
                readCatalog(),
                "INR",
                persistence.countRooms(),
                persistence.countReservations(),
                persistence.countFolios(),
                Instant.now()
        );
    }
    public <T> com.aurelia.hotel.dto.PagedResponse<T> getPagedRecords(
            String collection,
            Class<T> elementType,
            int page,
            int size,
            String search,
            String status) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be zero or greater");
        }
        if (size <= 0 || size > com.aurelia.hotel.utility.PaginationSupport.MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "size must be between 1 and " + com.aurelia.hotel.utility.PaginationSupport.MAX_PAGE_SIZE
            );
        }
        String normalizedSearch = search == null ? "" : search.trim();
        String normalizedStatus = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        if (persistence == null) {
            throw new IllegalStateException("Database-backed collection paging is not configured");
        }
        return persistence.pageRecords(collection, elementType, page, size, normalizedSearch, normalizedStatus);
    }

    public com.aurelia.hotel.dto.PagedResponse<GuestCrmRecord> getPagedGuestCrmRecords(
            int page, int size, String search) {
        validatePage(page, size);
        return persistence.pageGuestCrmRecords(page, size, search == null ? "" : search.trim());
    }

    private void validatePage(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("page must be zero or greater");
        if (size <= 0 || size > com.aurelia.hotel.utility.PaginationSupport.MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "size must be between 1 and " + com.aurelia.hotel.utility.PaginationSupport.MAX_PAGE_SIZE);
        }
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("connected").data(getSummary()));
        } catch (IOException | IllegalStateException ignored) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    void broadcastSnapshot(String reason) {
        PropertySummary summary = getSummary();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("state_update").data(Map.of("reason", reason, "summary", summary)));
            } catch (IOException | IllegalStateException e) {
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

    public Map<String, Object> updatePropertySettings(Map<String, Object> body) {
        var currentSettings = persistence.readSettings();
        String nextPropertyName = currentSettings == null || currentSettings.getPropertyName() == null ? "" : currentSettings.getPropertyName();
        String nextPropertyGstin = currentSettings == null || currentSettings.getPropertyGstin() == null ? "" : currentSettings.getPropertyGstin();
        String nextPropertyAddress = currentSettings == null || currentSettings.getPropertyAddress() == null ? "" : currentSettings.getPropertyAddress();
        GstConfig previousGstConfig = readGstConfig();
        GstConfig nextGstConfig = previousGstConfig;
        if (nextGstConfig == null && body.get("gstConfig") instanceof Map<?, ?> cfg) {
            for (String key : List.of(
                "lowSlabMax", "midSlabMax", "midSlabRate", "highSlabRate", "diningGstRate", "spaGstRate"
            )) {
                if (!(cfg.get(key) instanceof Number)) {
                    throw new IllegalArgumentException("All GST settings must be numeric when configuring GST for the first time");
                }
            }
        }
        if (body.get("propertyName") instanceof String name && !name.isBlank()) {
            nextPropertyName = name.trim();
        }
        if (body.get("propertyGstin") instanceof String gstin && !gstin.isBlank()) {
            nextPropertyGstin = gstin.trim().toUpperCase();
        }
        if (body.get("propertyAddress") instanceof String addr && !addr.isBlank()) {
            nextPropertyAddress = addr.trim();
        }
        if (body.get("gstConfig") instanceof Map<?, ?> cfg) {
            BigDecimal low = cfg.get("lowSlabMax") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : nextGstConfig.lowSlabMaxInr();
            BigDecimal mid = cfg.get("midSlabMax") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : nextGstConfig.midSlabMaxInr();
            int midRate = cfg.get("midSlabRate") instanceof Number n
                ? n.intValue() : nextGstConfig.midSlabRatePct();
            int highRate = cfg.get("highSlabRate") instanceof Number n
                ? n.intValue() : nextGstConfig.highSlabRatePct();
            int diningRate = cfg.get("diningGstRate") instanceof Number n
                ? n.intValue() : nextGstConfig.diningGstRatePct();
            int spaRate = cfg.get("spaGstRate") instanceof Number n
                ? n.intValue() : nextGstConfig.spaGstRatePct();
            nextGstConfig = new GstConfig(low, mid, midRate, highRate, diningRate, spaRate);
        }
        if (!Objects.equals(previousGstConfig, nextGstConfig)) {
            recordAudit("Rate Changes", "Tax Rates Updated", "Updated property GST rates", "property");
        }
        persistence.savePropertySettings(nextPropertyName, nextPropertyGstin, nextPropertyAddress, nextGstConfig);
        broadcastSnapshotAfterCommit("property_settings_updated");
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("propertyName", nextPropertyName);
        settings.put("propertyGstin", nextPropertyGstin);
        settings.put("propertyAddress", nextPropertyAddress);
        settings.put("gstConfig", nextGstConfig);
        return settings;
    }

    @SuppressWarnings("unchecked")
    public PropertyCatalog updateCatalog(Map<String, Object> body) {
        PropertyCatalog catalog = readCatalog();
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
                for (Room room : persistence.findAllRooms()) {

                    String tierName = room.tier();

                    if (tierName == null || tierName.isBlank()) {
                        continue;
                    }

                    String tierPhoto = tierPhotoMap.get(
                            tierName.toLowerCase(Locale.ROOT)
                    );

                    if (tierPhoto == null) {
                        continue;
                    }

                    if (room.image() == null
                            || room.image().isBlank()
                            || room.image().startsWith("/images/")) {

                        Room updatedRoom = new Room(
                                room.number(),
                                room.floor(),
                                room.wing(),
                                room.tier(),
                                room.nightlyRateInr(),
                                room.gstRateOverridePct(),
                                room.maxGuests(),
                                room.sqm(),
                                room.status(),
                                room.housekeeping(),
                                room.assignedAttendant(),
                                room.currentReservationId(),
                                tierPhoto,
                                room.amenities(),
                                Instant.now()
                        );

                        persistence.saveRoom(updatedRoom);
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

        PropertyCatalog nextCatalog = new PropertyCatalog(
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
        persistCatalog(nextCatalog);
        broadcastSnapshotAfterCommit("catalog_updated");
        return nextCatalog;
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

    public Reservation createReservation(Map<String, Object> body) {
        String guestName = body.get("guestName") instanceof String s ? s.trim() : "";
        if (guestName.isBlank()) {
            throw new IllegalArgumentException("Guest name is required");
        }
        String rawTier = body.get("roomTier") instanceof String t ? t.trim() : "";
        String roomTier = rawTier.isBlank() ? "Any Available" : rawTier;

        PropertyCatalog catalog = readCatalog();
        String defaultIdType = catalog.idTypes().isEmpty() ? "" : catalog.idTypes().get(0);
        String idType = body.get("idType") instanceof String idt && !idt.isBlank() ? idt.trim() : defaultIdType;
        String defaultLoyalty = catalog.loyaltyTiers().isEmpty() ? "" : catalog.loyaltyTiers().get(0);
        String loyaltyTier = body.get("loyaltyTier") instanceof String lt && !lt.isBlank() ? lt.trim() : defaultLoyalty;
        String defaultSource = catalog.bookingSources().isEmpty() ? "" : catalog.bookingSources().get(0);
        String source = body.get("source") instanceof String src && !src.isBlank() ? src.trim() : defaultSource;

        addIfAbsent(catalog.idTypes(), idType);
        addIfAbsent(catalog.loyaltyTiers(), loyaltyTier);
        addIfAbsent(catalog.bookingSources(), source);
        persistCatalog(catalog);

        int nights = body.get("nights") instanceof Number n && n.intValue() > 0 ? n.intValue() : 1;
        String checkInDate = body.get("checkInDate") instanceof String d && !d.isBlank() ? d.trim() : LocalDate.now().toString();
        LocalDate parsedCheckIn = LocalDate.parse(checkInDate);
        String checkOutDate;
        if (body.get("checkOutDate") instanceof String d && !d.isBlank()) {
            checkOutDate = d.trim();
            LocalDate parsedCheckOut = LocalDate.parse(checkOutDate);
            long between = ChronoUnit.DAYS.between(parsedCheckIn, parsedCheckOut);
            if (between <= 0) {
                throw new IllegalArgumentException("checkOutDate must be after checkInDate");
            }
            nights = Math.toIntExact(between);
        } else {
            checkOutDate = parsedCheckIn.plusDays(nights).toString();
        }

        RoomTierDefinition tierDef = findTierDef(catalog, roomTier);
        BigDecimal nightlyRate;
        if (body.get("nightlyRate") instanceof Number rn && rn.doubleValue() > 0) {
            nightlyRate = BigDecimal.valueOf(Math.round(rn.doubleValue()));
        } else if (tierDef != null) {
            nightlyRate = tierDef.defaultRateInr();
        } else {
            nightlyRate = persistence == null ? BigDecimal.ZERO
                    : persistence.findFirstAvailableRoom().map(Room::nightlyRateInr).orElse(BigDecimal.ZERO);
        }

        String requestedRoom = body.get("roomNumber") instanceof String rn && !rn.isBlank() ? rn.trim() : null;
        Room roomToReserve = null;
        if (requestedRoom != null) {
            roomToReserve = persistence.findRoom(requestedRoom)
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
            boolean hasConflict =
                    persistence.hasOverlappingReservation(
                            requestedRoom,
                            checkInDate,
                            checkOutDate,
                            ""
                    );
            if (hasConflict) {
                throw new IllegalStateException(
                        "Room " + requestedRoom
                                + " is already booked for the selected dates"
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
        persistence.saveReservation(created);
        ensureGuestProfile(created);
        if (roomToReserve != null) {
            persistence.saveRoom(new Room(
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
        broadcastSnapshotAfterCommit("reservation_created_" + code);
        return created;
    }

    public Reservation autoCheckIn(String reservationId, String preferredRoom) {
        Reservation res = persistence.findReservation(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation not found"));
        if ("Checked-In".equalsIgnoreCase(res.stage())) return res;

        if (res.checkedOut()
                || "Checked-Out".equalsIgnoreCase(res.stage())
                || "Cancelled".equalsIgnoreCase(res.stage())
                || "No-Show".equalsIgnoreCase(res.stage())) {

            throw new IllegalStateException(
                    "Reservation cannot be checked in: " + res.stage()
            );
        }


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

        Room matched = persistence.findRoomsForCheckIn(targetRoom, anyTier ? null : res.roomTier()).stream()
            .filter(r -> (anyTier || r.tier().equalsIgnoreCase(res.roomTier()))
                && (targetRoom == null || r.number().equalsIgnoreCase(targetRoom))
                && ((r.currentReservationId() == null
                        && "Available".equalsIgnoreCase(r.status()))
                    || (res.id().equals(r.currentReservationId())
                        && ("Available".equalsIgnoreCase(r.status())
                            || "Reserved".equalsIgnoreCase(r.status()))))
                && ("Inspected".equalsIgnoreCase(r.housekeeping()) || "Clean".equalsIgnoreCase(r.housekeeping()))
                && !persistence.hasOverlappingReservation(r.number(), res.checkInDate(), res.checkOutDate(), res.id()))
            .sorted(Comparator.comparing((Room r) -> !"Inspected".equalsIgnoreCase(r.housekeeping())).thenComparing(Room::floor, Comparator.reverseOrder()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No clean " + (anyTier ? "any-tier" : res.roomTier()) + " room available"));

        String keyCode = "DK-" + matched.number() + "-" + (1000 + KEY_RANDOM.nextInt(9000));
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
        persistence.saveReservation(checkedIn);

        persistence.saveRoom(new Room(
            matched.number(), matched.floor(), matched.wing(), matched.tier(),
            matched.nightlyRateInr(), matched.gstRateOverridePct(), matched.maxGuests(), matched.sqm(),
            "Occupied", matched.housekeeping(), matched.assignedAttendant(), checkedIn.id(),
            matched.image(), matched.amenities(), Instant.now()
        ));

        postInitialGstFolio(checkedIn, matched);
        recordAudit("Booking Changes", "Guest Checked In", "Checked in " + checkedIn.guestName() + " to room " + matched.number(), checkedIn.id());
        recordAudit("Room Updates", "Room Occupied", "Assigned room " + matched.number() + " to " + checkedIn.guestName(), matched.number());
        broadcastSnapshotAfterCommit("auto_checkin_" + checkedIn.confirmationCode());
        return checkedIn;
    }

    private void postInitialGstFolio(Reservation res, Room room) {
        boolean alreadyHasRoomCharge = persistence.findFolioItems(res.id()).stream()
            .anyMatch(f -> f.reservationId().equals(res.id()) && "Room Charge".equalsIgnoreCase(f.category()));
        if (alreadyHasRoomCharge) return;

        BigDecimal roomTotal = res.nightlyRateInr().multiply(BigDecimal.valueOf(res.nights())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstRate = HotelModels.calculateRoomGstRate(res.nightlyRateInr(), readGstConfig(), room.gstRateOverridePct());
        BigDecimal gstAmount = HotelModels.computeGstAmount(roomTotal, gstRate);
        int gstPct = gstRate.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        Instant now = Instant.now();

        persistence.saveFolioItem(new FolioItem(
            "fi-" + UUID.randomUUID() + "-rm", res.id(), "Room Charge",
            res.roomTier() + " Room " + room.number() + " (" + res.nights() + " Nights)",
            "996311", res.nights(), res.nightlyRateInr(), roomTotal, null, now
        ));
        if (gstAmount.compareTo(BigDecimal.ZERO) > 0) {
            persistence.saveFolioItem(new FolioItem(
                "fi-" + UUID.randomUUID() + "-gst", res.id(), "CGST / SGST",
                "Room GST " + gstPct + "% (" + (gstPct / 2.0) + "% CGST + " + (gstPct / 2.0) + "% SGST)",
                "996311", 1, gstAmount, gstAmount, null, now
            ));
        }
        recordAudit("Payment Actions", "Initial Room Charge Posted", "Posted room charge and GST for " + res.guestName(), res.id());
    }

    @Transactional
    public Reservation extendStay(
            String reservationId,
            int additionalNights) {

        // 1. Validate input.
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation ID is required");
        }

        if (additionalNights <= 0) {
            throw new IllegalArgumentException(
                    "Additional nights must be positive");
        }

        // 2. Retrieve reservation from PostgreSQL.
        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        // 3. Only checked-in guests can extend their stay.
        if (!"Checked-In".equalsIgnoreCase(
                reservation.stage())
                || reservation.checkedOut()) {

            throw new IllegalStateException(
                    "Only checked-in guests can extend their stay"
            );
        }

        // 4. Verify assigned room.
        String roomNumber = reservation.roomNumber();

        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalStateException(
                    "Reservation has no assigned room");
        }

        Room room = persistence
                .findRoom(roomNumber)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Assigned room not found: " + roomNumber
                        )
                );

        if (!reservationId.equals(
                room.currentReservationId())) {

            throw new IllegalStateException(
                    "Room is not assigned to this reservation"
            );
        }

        if (!"Occupied".equalsIgnoreCase(room.status())) {
            throw new IllegalStateException(
                    "Assigned room is not marked as occupied"
            );
        }

        // 5. Calculate extended dates.
        LocalDate currentCheckout =
                LocalDate.parse(reservation.checkOutDate());

        LocalDate newCheckout =
                currentCheckout.plusDays(additionalNights);

        int newTotalNights = Math.addExact(
                reservation.nights(),
                additionalNights
        );

        // 6. Validate the existing nightly rate.
        BigDecimal nightlyRate =
                reservation.nightlyRateInr();

        if (nightlyRate == null
                || nightlyRate.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalStateException(
                    "Reservation has an invalid nightly rate"
            );
        }

        // 7. Calculate additional room charge.
        BigDecimal additionalRoomCharge = nightlyRate
                .multiply(BigDecimal.valueOf(additionalNights))
                .setScale(2, RoundingMode.HALF_UP);

        // 8. Calculate additional room GST.
        BigDecimal gstRate =
                HotelModels.calculateRoomGstRate(
                        nightlyRate,
                        readGstConfig(),
                        room.gstRateOverridePct()
                );

        BigDecimal additionalGst =
                HotelModels.computeGstAmount(
                        additionalRoomCharge,
                        gstRate
                );

        int gstPercentage = gstRate
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();

        Instant now = Instant.now();

        // 9. Create updated reservation.
        // Preserve all existing checkout and digital-key fields.
        Reservation extendedReservation = new Reservation(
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
                newCheckout.toString(),
                newTotalNights,
                nightlyRate,
                reservation.stage(),
                reservation.idVerified(),
                reservation.cardOrUpiPreAuth(),
                reservation.digitalKeyIssued(),
                reservation.digitalKeyCode(),
                reservation.checkedOut(),
                reservation.checkedOutAt(),
                reservation.checkoutPaymentMethod(),
                reservation.digitalKeyDisabled()
        );

        // 10. Save reservation to PostgreSQL.
        persistence.saveReservation(extendedReservation);

        // 11. Post additional room charge.
        // Use a unique transaction ID.
        FolioItem roomChargeItem = new FolioItem(
                UUID.randomUUID().toString(),
                reservationId,
                "Room Charge",
                "Extended stay: Room " + room.number()
                        + " (" + additionalNights + " Nights)",
                "996311",
                additionalNights,
                nightlyRate,
                additionalRoomCharge,
                null,
                now
        );

        persistence.saveFolioItem(roomChargeItem);

        // 12. Post additional GST when applicable.
        if (additionalGst.compareTo(BigDecimal.ZERO) > 0) {

            FolioItem gstItem = new FolioItem(
                    UUID.randomUUID().toString(),
                    reservationId,
                    "CGST / SGST",
                    "Extended stay room GST "
                            + gstPercentage + "%",
                    "996311",
                    1,
                    additionalGst,
                    additionalGst,
                    null,
                    now
            );

            persistence.saveFolioItem(gstItem);
        }

        // 13. Audit the extension.
        recordAudit(
                "Booking Changes",
                "Stay Extended",
                "Extended stay by "
                        + additionalNights
                        + " night(s), new checkout "
                        + newCheckout,
                reservationId
        );

        // 14. Broadcast only after database commit.
        String eventReason =
                "stay_extended_" + reservation.confirmationCode();

        broadcastSnapshotAfterCommit(eventReason);

        return extendedReservation;
    }

    @Transactional
    public Reservation moveReservation(
            String reservationId,
            String roomNumber) {

        // 1. Validate reservation ID
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation ID is required");
        }

        // 2. Validate destination room number
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Destination room number is required");
        }

        String destinationRoomNumber = roomNumber.trim();

        // 3. Load reservation from PostgreSQL
        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        // 4. Verify that the guest is checked in
        if (!"Checked-In".equalsIgnoreCase(reservation.stage())
                || reservation.checkedOut()) {

            throw new IllegalStateException(
                    "Only checked-in guests can move rooms");
        }

        String sourceRoomNumber = reservation.roomNumber();

        if (sourceRoomNumber == null
                || sourceRoomNumber.isBlank()) {

            throw new IllegalStateException(
                    "Reservation has no assigned room");
        }

        // 5. Prevent moving to the current room
        if (sourceRoomNumber.equalsIgnoreCase(
                destinationRoomNumber)) {

            throw new IllegalArgumentException(
                    "Guest is already assigned to room "
                            + destinationRoomNumber);
        }

        // 6. Load source room from PostgreSQL
        Room sourceRoom = persistence
                .findRoom(sourceRoomNumber)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Current room not found: "
                                        + sourceRoomNumber
                        )
                );

        // 7. Load destination room from PostgreSQL
        Room destinationRoom = persistence
                .findRoom(destinationRoomNumber)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Destination room not found: "
                                        + destinationRoomNumber
                        )
                );

        // 8. Validate source room assignment
        if (!reservationId.equals(
                sourceRoom.currentReservationId())) {

            throw new IllegalStateException(
                    "Reservation is not linked to its current room");
        }

        if (!"Occupied".equalsIgnoreCase(
                sourceRoom.status())) {

            throw new IllegalStateException(
                    "Current room is not marked as occupied");
        }

        // 9. Validate destination room availability
        if (destinationRoom.currentReservationId() != null
                && !destinationRoom.currentReservationId().isBlank()) {

            throw new IllegalStateException(
                    "Destination room is already assigned");
        }

        if (!"Available".equalsIgnoreCase(
                destinationRoom.status())) {

            throw new IllegalStateException(
                    "Destination room is not available");
        }

        // 10. Validate housekeeping status
        boolean destinationReady =
                "Clean".equalsIgnoreCase(
                        destinationRoom.housekeeping())
                        ||
                        "Inspected".equalsIgnoreCase(
                                destinationRoom.housekeeping());

        if (!destinationReady) {

            throw new IllegalStateException(
                    "Destination room must be clean or inspected");
        }

        if (persistence.hasOverlappingReservation(
                destinationRoomNumber,
                reservation.checkInDate(),
                reservation.checkOutDate(),
                reservationId)) {

            throw new IllegalStateException(
                    "Destination room " + destinationRoomNumber
                            + " has an overlapping reservation");
        }

        Instant now = Instant.now();

        // 11. Release the original room
        Room releasedSourceRoom = new Room(
                sourceRoom.number(),
                sourceRoom.floor(),
                sourceRoom.wing(),
                sourceRoom.tier(),
                sourceRoom.nightlyRateInr(),
                sourceRoom.gstRateOverridePct(),
                sourceRoom.maxGuests(),
                sourceRoom.sqm(),
                "Available",
                "Dirty",
                sourceRoom.assignedAttendant(),
                null,
                sourceRoom.image(),
                sourceRoom.amenities(),
                now
        );

        // 12. Occupy the destination room
        Room occupiedDestinationRoom = new Room(
                destinationRoom.number(),
                destinationRoom.floor(),
                destinationRoom.wing(),
                destinationRoom.tier(),
                destinationRoom.nightlyRateInr(),
                destinationRoom.gstRateOverridePct(),
                destinationRoom.maxGuests(),
                destinationRoom.sqm(),
                "Occupied",
                destinationRoom.housekeeping(),
                destinationRoom.assignedAttendant(),
                reservationId,
                destinationRoom.image(),
                destinationRoom.amenities(),
                now
        );

        // 13. Update the reservation
        // Preserve existing booking and checkout information.
        // The old digital key is invalidated in the PMS.
        Reservation updatedReservation = new Reservation(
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
                destinationRoom.tier(),
                destinationRoom.number(),
                reservation.checkInDate(),
                reservation.checkOutDate(),
                reservation.nights(),
                reservation.nightlyRateInr(),
                reservation.stage(),
                reservation.idVerified(),
                reservation.cardOrUpiPreAuth(),
                false,
                null,
                reservation.checkedOut(),
                reservation.checkedOutAt(),
                reservation.checkoutPaymentMethod(),
                true
        );

        // 14. Save both rooms to PostgreSQL
        persistence.saveRoom(releasedSourceRoom);

        persistence.saveRoom(occupiedDestinationRoom);

        // 15. Save updated reservation to PostgreSQL
        persistence.saveReservation(updatedReservation);

        // 16. Record booking audit
        recordAudit(
                "Booking Changes",
                "Room Move",
                "Moved guest "
                        + reservation.guestName()
                        + " from room "
                        + sourceRoom.number()
                        + " to room "
                        + destinationRoom.number(),
                reservationId
        );

        // 17. Record room audit
        recordAudit(
                "Room Updates",
                "Room Move",
                "Room assignment transferred from "
                        + sourceRoom.number()
                        + " to "
                        + destinationRoom.number(),
                reservationId
        );

        // 18. Notify Flutter clients after commit
        String eventReason =
                "room_moved_" + reservation.confirmationCode();

        broadcastSnapshotAfterCommit(eventReason);

        return updatedReservation;
    }


    private void requireCheckedIn(Reservation reservation) {
        if (!"Checked-In".equalsIgnoreCase(reservation.stage())) {
            throw new IllegalStateException("Operation requires a checked-in guest");
        }
    }

    public FolioItem addFolioItem(String reservationId, Map<String, Object> body) {
        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        if (reservation.checkedOut()
                || "Checked-Out".equalsIgnoreCase(reservation.stage())) {

            throw new IllegalStateException(
                    "Cannot add charges to a checked-out reservation"
            );
        }

        String category = body.get("category") instanceof String c && !c.isBlank() ? c.trim() : "Room Charge";
        String description = body.get("description") instanceof String d && !d.isBlank() ? d.trim() : category;
        int quantity = body.get("quantity") instanceof Number q && q.intValue() > 0 ? q.intValue() : 1;
        BigDecimal unitPrice = body.get("unitPrice") instanceof Number u ? BigDecimal.valueOf(u.doubleValue()) : BigDecimal.ZERO;

        PropertyCatalog catalog = readCatalog();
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
            "fi-" + UUID.randomUUID(),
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
        persistence.saveFolioItem(created);
        recordAudit(
            "Payment Actions",
            isCredit ? "Payment Posted" : "Charge Posted",
            description + " · " + totalAmount,
            reservationId
        );
        broadcastSnapshotAfterCommit("folio_item_" + reservationId);
        return created;
    }

    public FolioItem settleFolio(String reservationId, String paymentMethod) {

        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        if (reservation.checkedOut()
                || "Checked-Out".equalsIgnoreCase(reservation.stage())) {
            throw new IllegalStateException(
                    "Cannot settle a checked-out reservation"
            );
        }

        BigDecimal balance = persistence.findFolioItems(reservationId).stream()
            .map(FolioItem::amountInr)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (balance.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalStateException(
                    "Folio is already settled"
            );
        }

        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Folio has an overpayment requiring reconciliation"
            );
        }
        PropertyCatalog catalog = readCatalog();
        String defaultMethod = catalog.paymentMethods().isEmpty() ? "" : catalog.paymentMethods().get(0);
        String chosenMethod = (paymentMethod != null && !paymentMethod.isBlank()) ? paymentMethod.trim() : defaultMethod;
        if (chosenMethod.isBlank()) {
            throw new IllegalArgumentException("Payment method is required when no payment methods are configured");
        }
        addIfAbsent(catalog.paymentMethods(), chosenMethod);
        persistCatalog(catalog);

        FolioItem payment = new FolioItem(
            "fi-" + UUID.randomUUID() + "-pay", reservationId, "Payment",
            "Full Balance Settlement", null, 1, balance.negate(), balance.negate(),
            chosenMethod, Instant.now()
        );
        persistence.saveFolioItem(payment);
        recordAudit("Payment Actions", "Folio Settled", "Settled folio using " + chosenMethod, reservationId);
        broadcastSnapshotAfterCommit("folio_settled_" + reservationId);
        return payment;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceAsset> getMaintenanceAssets() {

        return persistence.findAllMaintenanceAssets()
                .stream()
                .sorted(Comparator.comparing(
                        MaintenanceAsset::name,
                        Comparator.nullsLast(
                                String.CASE_INSENSITIVE_ORDER
                        )
                ))
                .toList();
    }

    public MaintenanceAsset createMaintenanceAsset(Map<String, Object> body) {
        String name = requiredText(body, "name");
        String category = optionalText(body, "category", "General");
        String roomNumber = optionalText(body, "roomNumber", null);
        if (roomNumber != null && persistence.findRoom(roomNumber).isEmpty()) {
            throw new NoSuchElementException("Room not found: " + roomNumber);
        }
        Instant now = Instant.now();
        MaintenanceAsset asset = new MaintenanceAsset(
            UUID.randomUUID().toString(), name, category, roomNumber,
            optionalText(body, "status", "Active"),
            optionalText(body, "notes", ""), now, now
        );
        persistence.saveAsset(asset);
        recordAudit("Maintenance", "Asset Created", "Created asset " + name, asset.id());
        return asset;
    }

    public MaintenanceAsset updateMaintenanceAsset(String assetId, Map<String, Object> body) {
        MaintenanceAsset current = persistence.findAsset(assetId)
                .orElseThrow(() -> new NoSuchElementException("Maintenance asset not found: " + assetId));
        String nextRoom = body.containsKey("roomNumber")
            ? optionalText(body, "roomNumber", null)
            : current.roomNumber();
        if (nextRoom != null && persistence.findRoom(nextRoom).isEmpty()) {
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
        persistence.saveAsset(updated);
        recordAudit("Maintenance", "Asset Updated", "Updated asset " + updated.name(), assetId);
        return updated;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceTicket> getMaintenanceTickets() {

        return persistence.findAllMaintenanceTickets()
                .stream()
                .sorted(Comparator.comparing(
                        MaintenanceTicket::openedAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                ))
                .toList();
    }

    public MaintenanceTicket createMaintenanceTicket(Map<String, Object> body) {
        String title = requiredText(body, "title");
        String roomNumber = optionalText(body, "roomNumber", null);
        if (roomNumber != null && persistence.findRoom(roomNumber).isEmpty()) {
            throw new NoSuchElementException("Room not found: " + roomNumber);
        }
        String assetId = optionalText(body, "assetId", null);
        MaintenanceAsset asset = assetId == null ? null : persistence.findAsset(assetId)
                .orElseThrow(() -> new NoSuchElementException("Maintenance asset not found: " + assetId));
        String assignedTo = optionalText(body, "assignedTo", null);
        Instant now = Instant.now();
        MaintenanceTicket ticket = new MaintenanceTicket(
            UUID.randomUUID().toString(), roomNumber, assetId,
            asset == null ? optionalText(body, "assetName", null) : asset.name(),
            title, optionalText(body, "description", ""),
            normalizePriority(optionalText(body, "priority", "Normal")),
            assignedTo == null ? "Open" : "Assigned", assignedTo, now, null
        );
        persistence.saveTicket(ticket);
        recordAudit("Maintenance", "Ticket Opened", "Opened maintenance ticket: " + title, ticket.id());
        return ticket;
    }

    public MaintenanceTicket updateMaintenanceTicket(String ticketId, Map<String, Object> body) {
        MaintenanceTicket current = persistence.findTicket(ticketId)
                .orElseThrow(() -> new NoSuchElementException("Maintenance ticket not found: " + ticketId));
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
        persistence.saveTicket(updated);
        recordAudit("Maintenance", "Ticket Updated", "Updated ticket: " + updated.title() + " (" + status + ")", ticketId);
        return updated;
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

    @Transactional(readOnly = true)
    public List<GuestCrmRecord> getGuestCrmRecords() {

        return persistence.findAllGuestCrmRecords();
    }

    public GuestProfile updateGuestProfile(String profileId, Map<String, Object> body) {
        GuestProfile current = persistence.findGuest(profileId)
                .orElseThrow(() -> new NoSuchElementException("Guest profile not found: " + profileId));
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
        persistence.saveGuest(updated);
        recordAudit("Guest CRM", "Profile Updated", "Updated profile for " + updated.guestName(), profileId);
        return updated;
    }

    private GuestProfile ensureGuestProfile(Reservation reservation) {
        String identityKey = guestIdentityKey(reservation);
        Optional<GuestProfile> existing = persistence == null ? Optional.empty()
                : persistence.findGuestByIdentityKey(identityKey);
        if (existing.isPresent()) return existing.get();
        Instant now = Instant.now();
        GuestProfile profile = new GuestProfile(
            UUID.randomUUID().toString(), identityKey, reservation.guestName(),
            reservation.guestPhone(), reservation.guestEmail(), reservation.loyaltyTier(),
            List.of(), "", now, now
        );
        return persistence == null ? profile : persistence.saveGuest(profile);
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

    @Transactional(readOnly = true)
    public List<AuditLogEntry> getAuditLog() {

        return persistence.findAllAuditLogs()
                .stream()
                .sorted(Comparator.comparing(
                        AuditLogEntry::timestamp,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                ))
                .toList();
    }


    @Transactional(readOnly = true)
    public List<NightAuditRecord> getNightAudits() {

        return persistence.findAllNightAudits()
                .stream()
                .sorted(Comparator.comparing(
                        NightAuditRecord::runAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                ))
                .toList();
    }

    public NightAuditRecord runNightAudit(LocalDate businessDate) {
        LocalDate auditDate = businessDate == null ? LocalDate.now() : businessDate;
        String date = auditDate.toString();
        HotelTypedPersistenceService.NightAuditMetrics metrics = persistence.getNightAuditMetrics(date);

        NightAuditRecord record = new NightAuditRecord(
            UUID.randomUUID().toString(), auditDate, Instant.now(), currentActor(),
            metrics.arrivals(), metrics.departures(), metrics.inHouse(), metrics.dirtyRooms(),
            metrics.openTickets(), metrics.outstanding()
        );
        persistence.saveNightAudit(record);
        recordAudit("Night Audit", "Audit Run", "Night audit completed for " + date, record.id());
        broadcastSnapshotAfterCommit("night_audit_" + date);
        return record;
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())
            ? "system"
            : authentication.getName();
    }

    @Transactional
    public AuditBaseline captureAuditBaseline(
            String label) {

        String effectiveLabel =
                label != null && !label.isBlank()
                        ? label.trim()
                        : "Shift Baseline (" + LocalDate.now() + ")";

        AuditBaseline baseline =
                buildBaselineSnapshot(effectiveLabel);

        persistence.saveAuditBaseline(baseline);

        recordAudit(
                "Reports",
                "Baseline Captured",
                "Captured shift baseline: " + effectiveLabel,
                "audit-baseline"
        );

        broadcastSnapshotAfterCommit("baseline_captured");

        return baseline;
    }

     void broadcastSnapshotAfterCommit(String reason) {

        if (org.springframework.transaction.support
                .TransactionSynchronizationManager
                .isSynchronizationActive()) {

            org.springframework.transaction.support
                    .TransactionSynchronizationManager
                    .registerSynchronization(
                            new org.springframework.transaction.support
                                    .TransactionSynchronization() {

                                @Override
                                public void afterCommit() {
                                    broadcastSnapshot(reason);
                                }
                            }
                    );

        } else {
            broadcastSnapshot(reason);
        }
    }


    @Transactional(readOnly = true)
    public ShiftDiffReport computeShiftDiff() {

        // 1. Fetch the persisted baseline.
        AuditBaseline base = persistence.readAuditBaseline();

        if (base == null) {
            throw new IllegalStateException(
                    "No shift baseline exists. Capture a baseline first."
            );
        }

        // 2. Fetch current operational data from PostgreSQL.
        List<Room> currentRooms =
                persistence.findAllRooms();

        List<Reservation> currentReservations =
                persistence.findAllReservations();

        List<FolioItem> currentFolioItems =
                persistence.findAllFolioItems();

        // 3. Calculate occupancy changes.
        int baseOccupied = (int) base.rooms()
                .stream()
                .filter(room ->
                        "Occupied".equalsIgnoreCase(room.status()))
                .count();

        int currentOccupied = (int) currentRooms
                .stream()
                .filter(room ->
                        "Occupied".equalsIgnoreCase(room.status()))
                .count();

        // 4. Calculate financial totals.
        BigDecimal baseGross =
                sumPositiveFolioAmounts(base.folioItems());

        BigDecimal currentGross =
                sumPositiveFolioAmounts(currentFolioItems);

        BigDecimal basePaid =
                sumNegativeFolioAmounts(base.folioItems());

        BigDecimal currentPaid =
                sumNegativeFolioAmounts(currentFolioItems);

        BigDecimal baseBalance =
                baseGross.subtract(basePaid);

        BigDecimal currentBalance =
                currentGross.subtract(currentPaid);

        // 5. Index previous rooms.
        Map<String, Room> previousRooms = new HashMap<>();

        for (Room room : base.rooms()) {
            previousRooms.put(room.number(), room);
        }

        Map<String, Room> liveRooms = new HashMap<>();

        for (Room room : currentRooms) {
            liveRooms.put(room.number(), room);
        }

        // 6. Compare rooms.
        List<RoomDiffEntry> roomDiffs = new ArrayList<>();

        for (Room current : currentRooms) {

            Room previous = previousRooms.get(current.number());

            if (previous == null) {

                roomDiffs.add(new RoomDiffEntry(
                        current.number(),
                        current.tier(),
                        List.of("New Room Created"),
                        BigDecimal.ZERO,
                        current.nightlyRateInr()
                ));

                continue;
            }

            List<String> changes = new ArrayList<>();

            if (!Objects.equals(previous.status(), current.status())) {
                changes.add(
                        "Status: " + previous.status()
                                + " -> " + current.status()
                );
            }

            if (!Objects.equals(
                    previous.housekeeping(),
                    current.housekeeping())) {

                changes.add(
                        "Housekeeping: " + previous.housekeeping()
                                + " -> " + current.housekeeping()
                );
            }

            if (!Objects.equals(previous.tier(), current.tier())) {
                changes.add(
                        "Tier: " + previous.tier()
                                + " -> " + current.tier()
                );
            }

            if (!Objects.equals(
                    previous.currentReservationId(),
                    current.currentReservationId())) {

                changes.add("Room assignment changed");
            }

            if (!Objects.equals(
                    previous.assignedAttendant(),
                    current.assignedAttendant())) {

                changes.add("Assigned attendant changed");
            }

            if (!Objects.equals(
                    previous.gstRateOverridePct(),
                    current.gstRateOverridePct())) {

                changes.add("GST override changed");
            }

            if (!sameAmount(previous.nightlyRateInr(), current.nightlyRateInr())) {

                changes.add(
                        "Rate: " + previous.nightlyRateInr()
                                + " -> " + current.nightlyRateInr()
                );
            }

            if (!changes.isEmpty()) {

                roomDiffs.add(new RoomDiffEntry(
                        current.number(),
                        current.tier(),
                        changes,
                        previous.nightlyRateInr(),
                        current.nightlyRateInr()
                ));
            }
        }

        // 7. Detect removed rooms.
        for (Room previous : base.rooms()) {

            if (!liveRooms.containsKey(previous.number())) {

                roomDiffs.add(new RoomDiffEntry(
                        previous.number(),
                        previous.tier(),
                        List.of("Room Removed"),
                        previous.nightlyRateInr(),
                        BigDecimal.ZERO
                ));
            }
        }

        // 8. Compare reservations.
        Map<String, Reservation> previousReservations =
                new HashMap<>();

        for (Reservation reservation : base.reservations()) {
            previousReservations.put(
                    reservation.id(),
                    reservation
            );
        }

        List<ReservationDiffEntry> reservationDiffs =
                new ArrayList<>();

        for (Reservation current : currentReservations) {

            Reservation previous =
                    previousReservations.get(current.id());

            if (previous == null) {

                reservationDiffs.add(
                        new ReservationDiffEntry(
                                current.confirmationCode(),
                                current.guestName(),
                                "New Booking",
                                current.roomTier()
                                        + " - " + current.stage()
                        )
                );

                continue;
            }

            List<String> changes = new ArrayList<>();

            if (!Objects.equals(previous.stage(), current.stage())) {

                changes.add(
                        "Stage: " + previous.stage()
                                + " -> " + current.stage()
                );
            }

            if (!Objects.equals(
                    previous.roomNumber(),
                    current.roomNumber())) {

                changes.add(
                        "Room: " + previous.roomNumber()
                                + " -> " + current.roomNumber()
                );
            }

            if (!Objects.equals(
                    previous.checkOutDate(),
                    current.checkOutDate())) {

                changes.add(
                        "Checkout: " + previous.checkOutDate()
                                + " -> " + current.checkOutDate()
                );
            }

            if (!changes.isEmpty()) {

                reservationDiffs.add(
                        new ReservationDiffEntry(
                                current.confirmationCode(),
                                current.guestName(),
                                "Updated",
                                String.join(" | ", changes)
                        )
                );
            }
        }

        // 9. Detect new folio transactions.
        Set<String> previousFolioIds =
                base.folioItems()
                        .stream()
                        .map(FolioItem::id)
                        .collect(java.util.stream.Collectors.toSet());

        Map<String, Reservation> reservationMap =
                new HashMap<>();

        for (Reservation reservation : currentReservations) {
            reservationMap.put(
                    reservation.id(),
                    reservation
            );
        }

        List<FolioDiffEntry> folioDiffs =
                new ArrayList<>();

        for (FolioItem item : currentFolioItems) {

            if (!previousFolioIds.contains(item.id())) {

                Reservation reservation =
                        reservationMap.get(item.reservationId());

                String guest = reservation != null
                        ? reservation.guestName()
                        : item.reservationId();

                folioDiffs.add(
                        new FolioDiffEntry(
                                "Posted",
                                guest,
                                item.category(),
                                item.description(),
                                item.amountInr()
                        )
                );
            }
        }

        // 10. Compare settings.
        List<String> settingsChanges = new ArrayList<>();

        if (!Objects.equals(base.propertyName(), readPropertyName())) {
            settingsChanges.add("Property name changed");
        }

        if (!Objects.equals(base.propertyGstin(), readPropertyGstin())) {
            settingsChanges.add("Property GSTIN changed");
        }

        if (!sameGstConfig(base.gstConfig(), readGstConfig())) {
            settingsChanges.add("GST configuration changed");
        }

        if (!sameCatalog(base.catalog(), readCatalog())) {
            settingsChanges.add("Property catalog changed");
        }

        // 11. Return the existing Flutter-compatible response.
        return new ShiftDiffReport(
                base.label(),
                base.capturedAt(),

                currentOccupied - baseOccupied,

                currentGross.subtract(baseGross),

                currentPaid.subtract(basePaid),

                currentBalance.subtract(baseBalance),

                roomDiffs,
                reservationDiffs,
                folioDiffs,
                settingsChanges
        );
    }


    private BigDecimal sumPositiveFolioAmounts(
            List<FolioItem> items) {

        return items.stream()
                .map(FolioItem::amountInr)
                .filter(Objects::nonNull)
                .filter(amount ->
                        amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    private BigDecimal sumNegativeFolioAmounts(
            List<FolioItem> items) {

        return items.stream()
                .map(FolioItem::amountInr)
                .filter(Objects::nonNull)
                .filter(amount ->
                        amount.compareTo(BigDecimal.ZERO) < 0)
                .map(BigDecimal::abs)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    private boolean sameGstConfig(GstConfig a, GstConfig b) {

        if (a == b) return true;
        if (a == null || b == null) return false;

        return sameAmount(a.lowSlabMaxInr(), b.lowSlabMaxInr())
                && sameAmount(a.midSlabMaxInr(), b.midSlabMaxInr())
                && a.midSlabRatePct() == b.midSlabRatePct()
                && a.highSlabRatePct() == b.highSlabRatePct()
                && a.diningGstRatePct() == b.diningGstRatePct()
                && a.spaGstRatePct() == b.spaGstRatePct();
    }


    private boolean sameCatalog(
            PropertyCatalog a,
            PropertyCatalog b) {

        if (a == b) return true;
        if (a == null || b == null) return false;

        return Objects.equals(
                catalogComparisonValue(a),
                catalogComparisonValue(b)
        );
    }


    private List<Object> catalogComparisonValue(PropertyCatalog c) {

        List<Object> tiers = c.roomTiers().stream()
                .map(tier -> (Object) Arrays.asList(
                        tier.name(),
                        tier.defaultRateInr(),
                        tier.rackRateInr(),
                        tier.defaultSqm(),
                        tier.defaultMaxGuests(),
                        tier.image()
                ))
                .toList();

        List<Object> categories = c.folioCategories().stream()
                .map(category -> (Object) Arrays.asList(
                        category.name(),
                        category.sacCode(),
                        category.type()
                ))
                .toList();

        return Arrays.asList(
                tiers,
                c.wings(),
                c.wingPhotos(),
                c.showHotelWing(),
                c.roomStatuses(),
                c.housekeepingStates(),
                c.idTypes(),
                c.loyaltyTiers(),
                c.bookingSources(),
                c.paymentMethods(),
                categories,
                c.attendants(),
                c.gstSlabsPct()
        );
    }

    @Transactional(readOnly = true)
    public CustomerBillDto generateCustomerBill(
            String reservationId) {

        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation ID is required");
        }

        // Load reservation from PostgreSQL
        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        // Load folio items from PostgreSQL
        List<FolioItem> items =
                persistence.findFolioItems(reservationId);

        List<FolioItem> charges = items.stream()
                .filter(item -> item.amountInr() != null)
                .filter(item ->
                        item.amountInr().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        List<FolioItem> payments = items.stream()
                .filter(item -> item.amountInr() != null)
                .filter(item ->
                        item.amountInr().compareTo(BigDecimal.ZERO) < 0)
                .toList();

        BigDecimal totalGst = charges.stream()
                .filter(item ->
                        "CGST / SGST".equalsIgnoreCase(item.category()))
                .map(FolioItem::amountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal grossTotal = charges.stream()
                .map(FolioItem::amountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxableSubtotal = grossTotal
                .subtract(totalGst)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal cgst = totalGst.divide(
                BigDecimal.valueOf(2),
                2,
                RoundingMode.HALF_UP
        );

        BigDecimal sgst = totalGst.subtract(cgst);

        BigDecimal paidTotal = payments.stream()
                .map(FolioItem::amountInr)
                .map(BigDecimal::abs)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal balancePayable = grossTotal
                .subtract(paidTotal)
                .setScale(2, RoundingMode.HALF_UP);

        boolean settled =
                balancePayable.compareTo(BigDecimal.ZERO) == 0;

        return new CustomerBillDto(
                "INV-" + reservation.confirmationCode(),
                LocalDate.now().toString(),
                readPropertyName(),
                readPropertyGstin(),
                readPropertyAddress(),
                reservation,
                charges,
                payments,
                taxableSubtotal,
                cgst,
                sgst,
                totalGst,
                grossTotal,
                paidTotal,
                balancePayable,
                settled,
                HotelModels.amountInIndianWords(grossTotal)
        );
    }
    @Transactional
    public CheckoutResponse completeCheckout(
            String reservationId,
            CheckoutRequest request) {

        // 1. Validate the request.
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation ID is required");
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Checkout request is required");
        }

        // 2. Load reservation from PostgreSQL.
        Reservation reservation = persistence
                .findReservation(reservationId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + reservationId
                        )
                );

        // 3. Prevent duplicate checkout.
        if (reservation.checkedOut()
                || "Checked-Out".equalsIgnoreCase(
                reservation.stage())) {

            throw new IllegalStateException(
                    "Guest has already checked out");
        }

        // 4. Checkout only checked-in guests.
        if (!"Checked-In".equalsIgnoreCase(
                reservation.stage())) {

            throw new IllegalStateException(
                    "Only checked-in guests can be checked out");
        }

        // 5. Verify the outstanding balance.
        CustomerBillDto bill =
                generateCustomerBill(reservationId);

        if (!bill.settled()) {
            throw new IllegalStateException(
                    "Cannot checkout. Outstanding balance ₹"
                            + bill.balancePayableInr());
        }

        // 6. Validate room assignment.
        String roomNumber = reservation.roomNumber();

        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalStateException(
                    "Reservation does not have an assigned room");
        }

        Room assignedRoom = persistence
                .findRoom(roomNumber)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Assigned room not found: " + roomNumber
                        )
                );

        if (!reservationId.equals(
                assignedRoom.currentReservationId())) {

            throw new IllegalStateException(
                    "Room is not assigned to this reservation");
        }

        // 7. Capture checkout timestamp.
        Instant checkoutTime = Instant.now();

        boolean disableDigitalKey =
                request.isDisableDigitalKey();

        String checkoutPaymentMethod =
                (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank())
                        ? request.getPaymentMethod().trim()
                        : reservation.checkoutPaymentMethod();

        // 8. Build updated reservation while preserving
        //    all original guest and booking information.
        Reservation updatedReservation = new Reservation(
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
                disableDigitalKey
                        ? false
                        : reservation.digitalKeyIssued(),
                disableDigitalKey
                        ? null
                        : reservation.digitalKeyCode(),
                true,
                checkoutTime,
                checkoutPaymentMethod,
                disableDigitalKey
                        ? true
                        : reservation.digitalKeyDisabled()
        );

        // 9. Persist reservation changes to PostgreSQL.
        persistence.saveReservation(updatedReservation);

        // 10. Release room if requested.
        if (request.isReleaseRoom()) {

            boolean markDirty =
                    request.isMarkRoomDirty()
                            || request.isCreateHousekeepingTask();

            String housekeepingStatus = markDirty
                    ? "Dirty"
                    : assignedRoom.housekeeping();

            Room releasedRoom = new Room(
                    assignedRoom.number(),
                    assignedRoom.floor(),
                    assignedRoom.wing(),
                    assignedRoom.tier(),
                    assignedRoom.nightlyRateInr(),
                    assignedRoom.gstRateOverridePct(),
                    assignedRoom.maxGuests(),
                    assignedRoom.sqm(),
                    "Available",
                    housekeepingStatus,
                    assignedRoom.assignedAttendant(),
                    null,
                    assignedRoom.image(),
                    assignedRoom.amenities(),
                    Instant.now()
            );

            // Persist room changes to PostgreSQL.
            persistence.saveRoom(releasedRoom);

            recordAudit(
                    "Room Updates",
                    "Room Released",
                    "Released room " + roomNumber,
                    roomNumber
            );
        }

        // 11. Record checkout audit.
        recordAudit(
                "Booking Changes",
                "Guest Checked Out",
                "Checked out guest "
                        + reservation.guestName(),
                reservationId
        );

        // 12. Notify Flutter clients.
        broadcastSnapshotAfterCommit("guest_checkout");

        // 13. Return the existing Flutter-compatible response.
        return CheckoutResponse.builder()
                .success(true)
                .reservationId(reservationId)
                .roomNumber(roomNumber)
                .guestName(reservation.guestName())
                .checkedOutAt(checkoutTime.toString())
                .message("Guest checked out successfully")
                .build();
    }


    private boolean sameAmount(BigDecimal a, BigDecimal b) {
        if (Objects.equals(a, b)) return true;
        if (a == null || b == null) return false;
        return a.compareTo(b) == 0;
    }

}
