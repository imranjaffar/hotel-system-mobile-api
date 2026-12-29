package com.aurelia.hotel.service;

import com.aurelia.hotel.dto.PagedResponse;
import com.aurelia.hotel.model.HotelModels.*;
import com.aurelia.hotel.persistence.*;
import com.aurelia.hotel.repository.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HotelTypedPersistenceService {

    private static final String PROPERTY_ID = "default";
    private static final String BASELINE_ID = "current";
    private static final String MIGRATION_ID = "hotel-state-to-typed-v1";

    private final LegacySnapshotRepository legacyRepository;
    private final HotelMigrationRepository migrationRepository;
    private final ObjectMapper objectMapper;

    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final FolioItemRepository folios;

    private final MaintenanceAssetRepository assets;
    private final MaintenanceTicketRepository tickets;
    private final GuestProfileRepository guests;

    private final AuditLogRepository audits;
    private final NightAuditRepository nightAudits;

    private final RoleRepository roles;
    private final RolePermissionRepository rolePermissions;

    private final PropertySettingsRepository settings;
    private final PropertyCatalogEntryRepository catalogEntries;

    private final AuditBaselineRepository baselines;
    private final BaselineRoomRepository baselineRooms;
    private final BaselineReservationRepository baselineReservations;
    private final BaselineFolioItemRepository baselineFolios;

    public HotelTypedPersistenceService(
            LegacySnapshotRepository legacyRepository,
            HotelMigrationRepository migrationRepository,
            ObjectMapper objectMapper,
            RoomRepository rooms,
            ReservationRepository reservations,
            FolioItemRepository folios,
            MaintenanceAssetRepository assets,
            MaintenanceTicketRepository tickets,
            GuestProfileRepository guests,
            AuditLogRepository audits,
            NightAuditRepository nightAudits,
            RoleRepository roles,
            RolePermissionRepository rolePermissions,
            PropertySettingsRepository settings,
            PropertyCatalogEntryRepository catalogEntries,
            AuditBaselineRepository baselines,
            BaselineRoomRepository baselineRooms,
            BaselineReservationRepository baselineReservations,
            BaselineFolioItemRepository baselineFolios) {

        this.legacyRepository = legacyRepository;
        this.migrationRepository = migrationRepository;
        this.objectMapper = objectMapper;

        this.rooms = rooms;
        this.reservations = reservations;
        this.folios = folios;

        this.assets = assets;
        this.tickets = tickets;
        this.guests = guests;

        this.audits = audits;
        this.nightAudits = nightAudits;

        this.roles = roles;
        this.rolePermissions = rolePermissions;

        this.settings = settings;
        this.catalogEntries = catalogEntries;

        this.baselines = baselines;
        this.baselineRooms = baselineRooms;
        this.baselineReservations = baselineReservations;
        this.baselineFolios = baselineFolios;
    }

    // ============================================================
    // COMMON HELPERS
    // ============================================================

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }

    private static String requiredKey(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
        return value.trim();
    }

    private static String externalKey(Long id, String existingKey) {
        if (existingKey != null && !existingKey.isBlank()) {
            return existingKey;
        }
        return id == null ? null : String.valueOf(id);
    }

    private <T> T value(
            Map<String, Object> source,
            String key,
            Class<T> type) throws JacksonException {

        Object raw = source.get(key);

        return raw == null
                ? null
                : objectMapper.readValue(
                objectMapper.writeValueAsString(raw),
                type
        );
    }

    private <T> T value(
            Map<String, Object> source,
            String key,
            TypeReference<T> type) throws JacksonException {

        Object raw = source.get(key);

        return raw == null
                ? null
                : objectMapper.readValue(
                objectMapper.writeValueAsString(raw),
                type
        );
    }

    // ============================================================
    // LEGACY MIGRATION
    // ============================================================

    @Transactional
    public void migrateLegacySnapshotOnce() {

        if (migrationRepository.existsByMigrationId(MIGRATION_ID)) {
            return;
        }

        legacyRepository.findByLegacyKey(PROPERTY_ID)
                .ifPresent(legacy -> {

                    try {
                        Map<String, Object> old =
                                objectMapper.readValue(
                                        legacy.getPayload(),
                                        new TypeReference<Map<String, Object>>() {}
                                );

                        savePropertySettings(
                                value(old, "propertyName", String.class),
                                value(old, "propertyGstin", String.class),
                                value(old, "propertyAddress", String.class),
                                value(old, "gstConfig", GstConfig.class)
                        );

                        PropertyCatalog catalog =
                                value(old, "catalog", PropertyCatalog.class);

                        if (catalog != null) {
                            writeCatalog(PROPERTY_ID, catalog);
                        }

                        safe(value(
                                old,
                                "rooms",
                                new TypeReference<List<Room>>() {}
                        )).forEach(this::saveRoom);

                        safe(value(
                                old,
                                "reservations",
                                new TypeReference<List<Reservation>>() {}
                        )).forEach(this::saveReservation);

                        safe(value(
                                old,
                                "folioItems",
                                new TypeReference<List<FolioItem>>() {}
                        )).forEach(this::saveFolioItem);

                        safe(value(
                                old,
                                "maintenanceAssets",
                                new TypeReference<List<MaintenanceAsset>>() {}
                        )).forEach(this::saveAsset);

                        safe(value(
                                old,
                                "maintenanceTickets",
                                new TypeReference<List<MaintenanceTicket>>() {}
                        )).forEach(this::saveTicket);

                        safe(value(
                                old,
                                "guestProfiles",
                                new TypeReference<List<GuestProfile>>() {}
                        )).forEach(this::saveGuest);

                        safe(value(
                                old,
                                "auditLog",
                                new TypeReference<List<AuditLogEntry>>() {}
                        )).forEach(this::recordAudit);

                        safe(value(
                                old,
                                "nightAudits",
                                new TypeReference<List<NightAuditRecord>>() {}
                        )).forEach(this::saveNightAudit);

                        syncRoles(safe(value(
                                old,
                                "roleDefinitions",
                                new TypeReference<List<RoleDefinition>>() {}
                        )));

                        AuditBaseline baseline =
                                value(old, "auditBaseline", AuditBaseline.class);

                        if (baseline != null) {
                            writeBaseline(baseline);
                        }

                    } catch (JacksonException ex) {
                        throw new IllegalStateException(
                                "Could not import legacy hotel state",
                                ex
                        );
                    }
                });

        migrationRepository.save(
                new HotelMigrationEntity(
                        MIGRATION_ID,
                        Instant.now()
                )
        );
    }

    // ============================================================
    // PROPERTY SETTINGS
    // ============================================================

    @Transactional(readOnly = true)
    public PropertySettingsEntity readSettings() {
        return settings.findByPropertyKey(PROPERTY_ID)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public GstConfig readGstConfig() {

        PropertySettingsEntity entity = readSettings();

        if (entity == null || entity.getLowSlabMaxInr() == null) {
            return null;
        }

        return new GstConfig(
                entity.getLowSlabMaxInr(),
                entity.getMidSlabMaxInr(),
                entity.getMidSlabRatePct(),
                entity.getHighSlabRatePct(),
                entity.getDiningGstRatePct(),
                entity.getSpaGstRatePct()
        );
    }

    @Transactional
    public void savePropertySettings(
            String propertyName,
            String propertyGstin,
            String propertyAddress,
            GstConfig gstConfig) {

        PropertySettingsEntity entity =
                settings.findByPropertyKey(PROPERTY_ID)
                        .orElse(null);

        if (entity == null) {
            entity = new PropertySettingsEntity(
                    PROPERTY_ID,
                    propertyName,
                    propertyGstin,
                    propertyAddress,
                    "INR",
                    gstConfig == null ? null : gstConfig.lowSlabMaxInr(),
                    gstConfig == null ? null : gstConfig.midSlabMaxInr(),
                    gstConfig == null ? 0 : gstConfig.midSlabRatePct(),
                    gstConfig == null ? 0 : gstConfig.highSlabRatePct(),
                    gstConfig == null ? 0 : gstConfig.diningGstRatePct(),
                    gstConfig == null ? 0 : gstConfig.spaGstRatePct()
            );
        } else {
            entity.setPropertyName(propertyName);
            entity.setPropertyGstin(propertyGstin);
            entity.setPropertyAddress(propertyAddress);

            entity.setLowSlabMaxInr(
                    gstConfig == null ? null : gstConfig.lowSlabMaxInr()
            );
            entity.setMidSlabMaxInr(
                    gstConfig == null ? null : gstConfig.midSlabMaxInr()
            );
            entity.setMidSlabRatePct(
                    gstConfig == null ? 0 : gstConfig.midSlabRatePct()
            );
            entity.setHighSlabRatePct(
                    gstConfig == null ? 0 : gstConfig.highSlabRatePct()
            );
            entity.setDiningGstRatePct(
                    gstConfig == null ? 0 : gstConfig.diningGstRatePct()
            );
            entity.setSpaGstRatePct(
                    gstConfig == null ? 0 : gstConfig.spaGstRatePct()
            );
        }

        settings.save(entity);
    }

    // ============================================================
    // ROOM OPERATIONS
    // ============================================================

    @Transactional(readOnly = true)
    public Optional<Room> findRoom(String number) {

        if (number == null || number.isBlank()) {
            return Optional.empty();
        }

        return rooms.findByNumber(number.trim())
                .map(HotelTypedPersistenceService::toRoom);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Room findRoomForUpdate(String roomNumber) {

        String number = requiredKey(roomNumber, "Room number");

        return rooms.findForUpdateByNumber(number)
                .map(HotelTypedPersistenceService::toRoom)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Room not found: " + number
                        )
                );
    }

    @Transactional(readOnly = true)
    public Optional<Room> findFirstAvailableRoom() {

        return rooms.findByStatus("Available")
                .stream()
                .filter(r -> r.getCurrentReservationId() == null)
                .findFirst()
                .map(HotelTypedPersistenceService::toRoom);
    }

    @Transactional(readOnly = true)
    public List<Room> findAvailableRoomsForTier(String tier) {

        return rooms.findByStatus("Available")
                .stream()
                .filter(r -> r.getCurrentReservationId() == null)
                .filter(r ->
                        tier == null
                                || tier.isBlank()
                                || tier.equalsIgnoreCase(r.getTier())
                )
                .map(HotelTypedPersistenceService::toRoom)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Room> findRoomsForCheckIn(
            String targetRoom,
            String tier) {

        if (targetRoom != null && !targetRoom.isBlank()) {

            return rooms.findByNumber(targetRoom.trim())
                    .map(r -> List.of(toRoom(r)))
                    .orElse(List.of());
        }

        return rooms.findByStatus("Available")
                .stream()
                .filter(r -> r.getCurrentReservationId() == null)
                .filter(r ->
                        tier == null
                                || tier.isBlank()
                                || tier.equalsIgnoreCase(r.getTier())
                )
                .map(HotelTypedPersistenceService::toRoom)
                .toList();
    }

    @Transactional
    public Room saveRoom(Room room) {

        Objects.requireNonNull(room, "Room is required");

        String number = requiredKey(room.number(), "Room number");

        RoomEntity entity = rooms.findByNumber(number)
                .orElseGet(() -> new RoomEntity(
                        number,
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
                        room.image(),
                        room.amenities(),
                        room.lastUpdated()
                ));

        entity.setFloor(room.floor());
        entity.setWing(room.wing());
        entity.setTier(room.tier());
        entity.setNightlyRateInr(room.nightlyRateInr());
        entity.setGstRateOverridePct(room.gstRateOverridePct());
        entity.setMaxGuests(room.maxGuests());
        entity.setSqm(room.sqm());
        entity.setStatus(room.status());
        entity.setHousekeeping(room.housekeeping());
        entity.setAssignedAttendant(room.assignedAttendant());
        entity.setCurrentReservationId(room.currentReservationId());
        entity.setImage(room.image());
        entity.setAmenities(room.amenities());
        entity.setLastUpdated(
                room.lastUpdated() == null
                        ? Instant.now()
                        : room.lastUpdated()
        );

        return toRoom(rooms.save(entity));
    }

    @Transactional
    public int updateRoomTierRate(
            String tier,
            BigDecimal nextRate,
            boolean hasOverride,
            Integer overridePct) {

        requiredKey(tier, "Room tier");

        if (nextRate == null || nextRate.signum() < 0) {
            throw new IllegalArgumentException(
                    "Nightly rate must be nonnegative"
            );
        }

        List<RoomEntity> matching = rooms.findByTier(tier);

        for (RoomEntity entity : matching) {
            entity.setNightlyRateInr(nextRate);

            if (hasOverride) {
                entity.setGstRateOverridePct(overridePct);
            }

            entity.setLastUpdated(Instant.now());
        }

        rooms.saveAll(matching);

        return matching.size();
    }

    @Transactional
    public boolean deleteRoom(String number) {

        String roomNumber = requiredKey(number, "Room number");

        Optional<RoomEntity> existing =
                rooms.findByNumber(roomNumber);

        if (existing.isEmpty()) {
            return false;
        }

        RoomEntity entity = existing.get();

        if (entity.getCurrentReservationId() != null) {
            throw new IllegalStateException(
                    "Cannot delete an assigned room"
            );
        }

        rooms.delete(entity);

        return true;
    }

    private static Room toRoom(RoomEntity e) {

        return new Room(
                e.getNumber(),
                nz(e.getFloor()),
                e.getWing(),
                e.getTier(),
                e.getNightlyRateInr(),
                e.getGstRateOverridePct(),
                nz(e.getMaxGuests()),
                nz(e.getSqm()),
                e.getStatus(),
                e.getHousekeeping(),
                e.getAssignedAttendant(),
                e.getCurrentReservationId(),
                e.getImage(),
                e.getAmenities(),
                e.getLastUpdated()
        );
    }

    // ============================================================
    // RESERVATION OPERATIONS
    // ============================================================

    @Transactional(readOnly = true)
    public Optional<Reservation> findReservation(String reservationKey) {

        if (reservationKey == null || reservationKey.isBlank()) {
            return Optional.empty();
        }

        return reservations.findByReservationKey(
                        reservationKey.trim()
                )
                .map(HotelTypedPersistenceService::toReservation);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Reservation findReservationForUpdate(String reservationKey) {

        String key = requiredKey(
                reservationKey,
                "Reservation identifier"
        );

        return reservations.findForUpdateByReservationKey(key)
                .map(HotelTypedPersistenceService::toReservation)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Reservation not found: " + key
                        )
                );
    }

    @Transactional
    public Reservation saveReservation(Reservation reservation) {

        Objects.requireNonNull(
                reservation,
                "Reservation is required"
        );

        String key = requiredKey(
                reservation.id(),
                "Reservation identifier"
        );

        ReservationEntity entity =
                reservations.findByReservationKey(key)
                        .orElseGet(() -> {
                            ReservationEntity created =
                                    new ReservationEntity();

                            created.setReservationKey(key);

                            return created;
                        });

        entity.setConfirmationCode(reservation.confirmationCode());
        entity.setGuestName(reservation.guestName());
        entity.setGuestPhone(reservation.guestPhone());
        entity.setGuestEmail(reservation.guestEmail());

        entity.setIdType(reservation.idType());
        entity.setIdLast4(reservation.idLast4());
        entity.setCompanyGstin(reservation.companyGstin());

        entity.setLoyaltyTier(reservation.loyaltyTier());
        entity.setSource(reservation.source());

        entity.setRoomTier(reservation.roomTier());
        entity.setRoomNumber(reservation.roomNumber());

        entity.setCheckInDate(reservation.checkInDate());
        entity.setCheckOutDate(reservation.checkOutDate());

        entity.setNights(reservation.nights());
        entity.setNightlyRateInr(reservation.nightlyRateInr());

        entity.setStage(reservation.stage());

        entity.setIdVerified(reservation.idVerified());
        entity.setCardOrUpiPreAuth(
                reservation.cardOrUpiPreAuth()
        );

        entity.setDigitalKeyIssued(
                reservation.digitalKeyIssued()
        );
        entity.setDigitalKeyCode(
                reservation.digitalKeyCode()
        );

        entity.setCheckedOut(reservation.checkedOut());
        entity.setCheckedOutAt(reservation.checkedOutAt());

        entity.setCheckoutPaymentMethod(
                reservation.checkoutPaymentMethod()
        );

        entity.setDigitalKeyDisabled(
                reservation.digitalKeyDisabled()
        );

        return toReservation(reservations.save(entity));
    }

    @Transactional(readOnly = true)
    public boolean hasOverlappingReservation(
            String roomNumber,
            String checkInDate,
            String checkOutDate,
            String excludeReservationId) {

        return reservations.countOverlappingReservations(
                roomNumber,
                checkInDate,
                checkOutDate,
                excludeReservationId
        ) > 0;
    }

    private static Reservation toReservation(ReservationEntity e) {

        return new Reservation(
                e.getReservationKey(),
                e.getConfirmationCode(),
                e.getGuestName(),
                e.getGuestPhone(),
                e.getGuestEmail(),
                e.getIdType(),
                e.getIdLast4(),
                e.getCompanyGstin(),
                e.getLoyaltyTier(),
                e.getSource(),
                e.getRoomTier(),
                e.getRoomNumber(),
                e.getCheckInDate(),
                e.getCheckOutDate(),
                e.getNights(),
                e.getNightlyRateInr(),
                e.getStage(),
                e.isIdVerified(),
                e.isCardOrUpiPreAuth(),
                Boolean.TRUE.equals(e.getDigitalKeyIssued()),
                e.getDigitalKeyCode(),
                e.isCheckedOut(),
                e.getCheckedOutAt(),
                e.getCheckoutPaymentMethod(),
                e.getDigitalKeyDisabled()
        );
    }

    // ============================================================
    // FOLIO OPERATIONS
    // ============================================================

    @Transactional(readOnly = true)
    public List<FolioItem> findFolioItems(String reservationId) {

        return folios.findByReservationIdOrderByCreatedAtAsc(
                        reservationId
                )
                .stream()
                .map(HotelTypedPersistenceService::toFolio)
                .toList();
    }

    @Transactional
    public FolioItem saveFolioItem(FolioItem item) {

        Objects.requireNonNull(item, "Folio item is required");

        String key = requiredKey(item.id(), "Folio identifier");

        if (folios.existsByFolioKey(key)) {
            throw new IllegalStateException(
                    "Folio transaction already exists: " + key
            );
        }

        FolioItemEntity entity = new FolioItemEntity(
                item.reservationId(),
                item.category(),
                item.description(),
                item.sacCode(),
                item.quantity(),
                item.unitPriceInr(),
                item.amountInr(),
                item.paymentMethod(),
                item.createdAt()
        );

        entity.setFolioKey(key);

        return toFolio(folios.save(entity));
    }

    @Transactional(readOnly = true)
    public BigDecimal sumFolioBalance(String reservationId) {

        return findFolioItems(reservationId)
                .stream()
                .map(FolioItem::amountInr)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static FolioItem toFolio(FolioItemEntity e) {

        return new FolioItem(
                externalKey(e.getId(), e.getFolioKey()),
                e.getReservationId(),
                e.getCategory(),
                e.getDescription(),
                e.getSacCode(),
                e.getQuantity(),
                e.getUnitPriceInr(),
                e.getAmountInr(),
                e.getPaymentMethod(),
                e.getCreatedAt()
        );
    }

    // ============================================================
    // GUEST PROFILE OPERATIONS
    // ============================================================

    @Transactional(readOnly = true)
    public Optional<GuestProfile> findGuest(String guestKey) {

        if (guestKey == null || guestKey.isBlank()) {
            return Optional.empty();
        }

        return guests.findByGuestKey(guestKey.trim())
                .map(HotelTypedPersistenceService::toGuest);
    }

    @Transactional(readOnly = true)
    public Optional<GuestProfile> findGuestByIdentityKey(
            String identityKey) {

        return guests.findByIdentityKey(identityKey)
                .map(HotelTypedPersistenceService::toGuest);
    }

    @Transactional
    public GuestProfile saveGuest(GuestProfile guest) {

        Objects.requireNonNull(guest, "Guest profile is required");

        String identityKey = requiredKey(
                guest.identityKey(),
                "Guest identity key"
        );

        GuestProfileEntity entity = null;

        if (guest.id() != null && !guest.id().isBlank()) {
            entity = guests.findByGuestKey(guest.id())
                    .orElse(null);
        }

        if (entity == null) {
            entity = guests.findByIdentityKey(identityKey)
                    .orElse(null);
        }

        if (entity == null) {
            entity = new GuestProfileEntity(
                    identityKey,
                    guest.guestName(),
                    guest.guestPhone(),
                    guest.guestEmail(),
                    guest.loyaltyTier(),
                    guest.preferences(),
                    guest.notes(),
                    guest.createdAt(),
                    guest.updatedAt()
            );

            entity.setGuestKey(
                    requiredKey(guest.id(), "Guest identifier")
            );
        } else {
            entity.setGuestName(guest.guestName());
            entity.setGuestPhone(guest.guestPhone());
            entity.setGuestEmail(guest.guestEmail());
            entity.setLoyaltyTier(guest.loyaltyTier());
            entity.setPreferences(guest.preferences());
            entity.setNotes(guest.notes());
            entity.setUpdatedAt(guest.updatedAt());
        }

        return toGuest(guests.save(entity));
    }

    private static GuestProfile toGuest(GuestProfileEntity e) {

        return new GuestProfile(
                externalKey(e.getId(), e.getGuestKey()),
                e.getIdentityKey(),
                e.getGuestName(),
                e.getGuestPhone(),
                e.getGuestEmail(),
                e.getLoyaltyTier(),
                e.getPreferences(),
                e.getNotes(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    // ============================================================
    // MAINTENANCE ASSETS
    // ============================================================

    @Transactional(readOnly = true)
    public Optional<MaintenanceAsset> findAsset(String assetKey) {

        if (assetKey == null || assetKey.isBlank()) {
            return Optional.empty();
        }

        return assets.findByAssetKey(assetKey.trim())
                .map(HotelTypedPersistenceService::toAsset);
    }

    @Transactional
    public MaintenanceAsset saveAsset(MaintenanceAsset asset) {

        Objects.requireNonNull(asset, "Asset is required");

        String key = requiredKey(asset.id(), "Asset identifier");

        MaintenanceAssetEntity entity =
                assets.findByAssetKey(key)
                        .orElseGet(() -> {
                            MaintenanceAssetEntity created =
                                    new MaintenanceAssetEntity(
                                            asset.name(),
                                            asset.category(),
                                            asset.roomNumber(),
                                            asset.status(),
                                            asset.notes(),
                                            asset.createdAt(),
                                            asset.updatedAt()
                                    );

                            created.setAssetKey(key);

                            return created;
                        });

        entity.setName(asset.name());
        entity.setCategory(asset.category());
        entity.setRoomNumber(asset.roomNumber());
        entity.setStatus(asset.status());
        entity.setNotes(asset.notes());
        entity.setUpdatedAt(asset.updatedAt());

        return toAsset(assets.save(entity));
    }

    private static MaintenanceAsset toAsset(
            MaintenanceAssetEntity e) {

        return new MaintenanceAsset(
                externalKey(e.getId(), e.getAssetKey()),
                e.getName(),
                e.getCategory(),
                e.getRoomNumber(),
                e.getStatus(),
                e.getNotes(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    // ============================================================
    // MAINTENANCE TICKETS
    // ============================================================

    @Transactional(readOnly = true)
    public Optional<MaintenanceTicket> findTicket(String ticketKey) {

        if (ticketKey == null || ticketKey.isBlank()) {
            return Optional.empty();
        }

        return tickets.findByTicketKey(ticketKey.trim())
                .map(this::toTicket);
    }

    @Transactional
    public MaintenanceTicket saveTicket(MaintenanceTicket ticket) {

        Objects.requireNonNull(ticket, "Ticket is required");

        String key = requiredKey(
                ticket.id(),
                "Maintenance ticket identifier"
        );

        MaintenanceTicketEntity entity =
                tickets.findByTicketKey(key)
                        .orElseGet(() -> {
                            MaintenanceTicketEntity created =
                                    new MaintenanceTicketEntity();

                            created.setTicketKey(key);

                            return created;
                        });

        entity.setRoomNumber(ticket.roomNumber());
        entity.setAssetName(ticket.assetName());
        entity.setTitle(ticket.title());
        entity.setDescription(ticket.description());
        entity.setPriority(ticket.priority());
        entity.setStatus(ticket.status());
        entity.setAssignedTo(ticket.assignedTo());
        entity.setOpenedAt(ticket.openedAt());
        entity.setCompletedAt(ticket.completedAt());

        if (ticket.assetId() == null || ticket.assetId().isBlank()) {
            entity.setAssetId(null);
        } else {
            MaintenanceAssetEntity asset =
                    assets.findByAssetKey(ticket.assetId())
                            .orElseThrow(() ->
                                    new NoSuchElementException(
                                            "Maintenance asset not found: "
                                                    + ticket.assetId()
                                    )
                            );

            entity.setAssetId(asset.getId());
        }

        return toTicket(tickets.save(entity));
    }

    private MaintenanceTicket toTicket(MaintenanceTicketEntity e) {

        String assetKey = null;

        if (e.getAssetId() != null) {
            assetKey = assets.findById(e.getAssetId())
                    .map(MaintenanceAssetEntity::getAssetKey)
                    .orElse(null);
        }

        return new MaintenanceTicket(
                externalKey(e.getId(), e.getTicketKey()),
                e.getRoomNumber(),
                assetKey,
                e.getAssetName(),
                e.getTitle(),
                e.getDescription(),
                e.getPriority(),
                e.getStatus(),
                e.getAssignedTo(),
                e.getOpenedAt(),
                e.getCompletedAt()
        );
    }

    // ============================================================
    // AUDIT LOGS
    // ============================================================

    @Transactional
    public AuditLogEntry recordAudit(AuditLogEntry entry) {

        Objects.requireNonNull(entry, "Audit entry is required");

        String key = requiredKey(
                entry.id(),
                "Audit identifier"
        );

        if (audits.existsByAuditKey(key)) {
            throw new IllegalStateException(
                    "Audit entry already exists: " + key
            );
        }

        AuditLogEntity entity = new AuditLogEntity(
                entry.timestamp(),
                entry.actor(),
                entry.category(),
                entry.action(),
                entry.summary(),
                entry.entityId()
        );

        entity.setAuditKey(key);

        return toAudit(audits.save(entity));
    }

    private static AuditLogEntry toAudit(AuditLogEntity e) {

        return new AuditLogEntry(
                externalKey(e.getId(), e.getAuditKey()),
                e.getTimestamp(),
                e.getActor(),
                e.getCategory(),
                e.getAction(),
                e.getSummary(),
                e.getEntityId()
        );
    }

    // ============================================================
    // NIGHT AUDITS
    // ============================================================

    @Transactional
    public NightAuditRecord saveNightAudit(NightAuditRecord record) {

        Objects.requireNonNull(
                record,
                "Night audit record is required"
        );

        String key = requiredKey(
                record.id(),
                "Night audit identifier"
        );

        if (nightAudits.existsByAuditKey(key)) {
            throw new IllegalStateException(
                    "Night audit already exists: " + key
            );
        }

        NightAuditEntity entity = new NightAuditEntity(
                record.businessDate(),
                record.runAt(),
                record.runBy(),
                record.arrivals(),
                record.departures(),
                record.inHouseGuests(),
                record.dirtyRooms(),
                record.openMaintenanceTickets(),
                record.outstandingBalanceInr()
        );

        entity.setAuditKey(key);

        return toNightAudit(nightAudits.save(entity));
    }

    private static NightAuditRecord toNightAudit(NightAuditEntity e) {

        return new NightAuditRecord(
                externalKey(e.getId(), e.getAuditKey()),
                e.getBusinessDate(),
                e.getRunAt(),
                e.getRunBy(),
                e.getArrivals(),
                e.getDepartures(),
                e.getInHouseGuests(),
                e.getDirtyRooms(),
                e.getOpenMaintenanceTickets(),
                e.getOutstandingBalanceInr()
        );
    }

    @Transactional(readOnly = true)
    public NightAuditMetrics getNightAuditMetrics(String date) {

        long arrivals =
                reservations.countByCheckInDateAndStageNot(
                        date,
                        "Checked-Out"
                );

        long departures =
                reservations.countByCheckOutDateAndStage(
                        date,
                        "Checked-In"
                );

        long inHouse =
                reservations.countByStage("Checked-In");

        long dirty =
                rooms.countDirtyOrTurnover(
                        "Dirty",
                        "Turnover"
                );

        long openTickets =
                tickets.countByStatusNotIgnoreCase("Completed");

        BigDecimal outstanding =
                folios.sumInHouseBalances();

        return new NightAuditMetrics(
                Math.toIntExact(arrivals),
                Math.toIntExact(departures),
                Math.toIntExact(inHouse),
                Math.toIntExact(dirty),
                Math.toIntExact(openTickets),
                outstanding == null
                        ? BigDecimal.ZERO
                        : outstanding.max(BigDecimal.ZERO)
        );
    }

    public static final class NightAuditMetrics {

        private final int arrivals;
        private final int departures;
        private final int inHouse;
        private final int dirtyRooms;
        private final int openTickets;
        private final BigDecimal outstanding;

        public NightAuditMetrics(
                int arrivals,
                int departures,
                int inHouse,
                int dirtyRooms,
                int openTickets,
                BigDecimal outstanding) {

            this.arrivals = arrivals;
            this.departures = departures;
            this.inHouse = inHouse;
            this.dirtyRooms = dirtyRooms;
            this.openTickets = openTickets;
            this.outstanding = outstanding;
        }

        public int arrivals() { return arrivals; }
        public int departures() { return departures; }
        public int inHouse() { return inHouse; }
        public int dirtyRooms() { return dirtyRooms; }
        public int openTickets() { return openTickets; }
        public BigDecimal outstanding() { return outstanding; }
    }

    // ============================================================
    // ROLE MANAGEMENT
    // ============================================================

    @Transactional(readOnly = true)
    public List<RoleDefinition> readRoles() {

        return roles.findAll()
                .stream()
                .map(role -> new RoleDefinition(
                        role.getName(),
                        rolePermissions
                                .findByRoleNameOrderByPositionAsc(
                                        role.getName()
                                )
                                .stream()
                                .map(RolePermissionEntity::getPermissionKey)
                                .toList()
                ))
                .toList();
    }

    @Transactional
    public void saveRoles(List<RoleDefinition> roleRows) {
        syncRoles(safe(roleRows));
    }

    private void syncRoles(List<RoleDefinition> nextRoles) {

        Set<String> nextNames = nextRoles.stream()
                .map(RoleDefinition::name)
                .collect(Collectors.toSet());

        List<RoleEntity> removed = roles.findAll()
                .stream()
                .filter(role -> !nextNames.contains(role.getName()))
                .toList();

        for (RoleEntity role : removed) {
            rolePermissions.deleteByRoleName(role.getName());
        }

        rolePermissions.flush();

        roles.deleteAll(removed);
        roles.flush();

        for (RoleDefinition role : nextRoles) {

            String name = requiredKey(
                    role.name(),
                    "Role name"
            );

            RoleEntity entity = roles.findByName(name)
                    .orElseGet(() -> new RoleEntity(name));

            roles.save(entity);

            rolePermissions.deleteByRoleName(name);
            rolePermissions.flush();

            List<String> permissions = safe(role.permissions());

            for (int i = 0; i < permissions.size(); i++) {

                rolePermissions.save(
                        new RolePermissionEntity(
                                name,
                                permissions.get(i),
                                i
                        )
                );
            }
        }
    }

    // ============================================================
    // PROPERTY CATALOG
    // ============================================================

    @Transactional(readOnly = true)
    public PropertyCatalog readPropertyCatalog() {
        return readCatalog(PROPERTY_ID);
    }

    @Transactional
    public void savePropertyCatalog(PropertyCatalog catalog) {
        writeCatalog(PROPERTY_ID, catalog);
    }

    private void writeCatalog(String owner, PropertyCatalog catalog) {

        catalogEntries.deleteByOwnerId(owner);
        catalogEntries.flush();

        if (catalog == null) {
            return;
        }

        List<PropertyCatalogEntryEntity> rows = new ArrayList<>();

        int position = 0;

        for (RoomTierDefinition tier : safe(catalog.roomTiers())) {
            rows.add(entry(
                    owner,
                    "ROOM_TIER",
                    tier.name(),
                    tier.image(),
                    null,
                    tier.defaultRateInr(),
                    tier.rackRateInr(),
                    tier.defaultSqm(),
                    tier.defaultMaxGuests(),
                    null,
                    position++
            ));
        }

        position = 0;

        for (String wing : safe(catalog.wings())) {
            rows.add(entry(
                    owner, "WING", wing,
                    null, null, null, null,
                    null, null, null, position++
            ));
        }

        if (catalog.wingPhotos() != null) {
            for (Map.Entry<String, String> photo
                    : catalog.wingPhotos().entrySet()) {

                rows.add(entry(
                        owner,
                        "WING_PHOTO",
                        photo.getKey(),
                        photo.getValue(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0
                ));
            }
        }

        rows.add(entry(
                owner,
                "SHOW_HOTEL_WING",
                "show",
                null,
                null,
                null,
                null,
                null,
                null,
                catalog.showHotelWing(),
                0
        ));

        rows.addAll(stringEntries(
                owner, "ROOM_STATUS", catalog.roomStatuses()
        ));

        rows.addAll(stringEntries(
                owner, "HOUSEKEEPING", catalog.housekeepingStates()
        ));

        rows.addAll(stringEntries(
                owner, "ID_TYPE", catalog.idTypes()
        ));

        rows.addAll(stringEntries(
                owner, "LOYALTY_TIER", catalog.loyaltyTiers()
        ));

        rows.addAll(stringEntries(
                owner, "BOOKING_SOURCE", catalog.bookingSources()
        ));

        rows.addAll(stringEntries(
                owner, "PAYMENT_METHOD", catalog.paymentMethods()
        ));

        rows.addAll(stringEntries(
                owner, "ATTENDANT", catalog.attendants()
        ));

        position = 0;

        for (FolioCategoryDefinition category
                : safe(catalog.folioCategories())) {

            rows.add(entry(
                    owner,
                    "FOLIO_CATEGORY",
                    category.name(),
                    category.sacCode(),
                    category.type(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    position++
            ));
        }

        position = 0;

        for (Integer slab : safe(catalog.gstSlabsPct())) {

            rows.add(entry(
                    owner,
                    "GST_SLAB",
                    String.valueOf(position),
                    null,
                    null,
                    null,
                    null,
                    slab,
                    null,
                    null,
                    position++
            ));
        }

        catalogEntries.saveAll(rows);
    }

    private List<PropertyCatalogEntryEntity> stringEntries(
            String owner,
            String category,
            List<String> values) {

        List<PropertyCatalogEntryEntity> result =
                new ArrayList<>();

        int position = 0;

        for (String value : safe(values)) {

            result.add(entry(
                    owner,
                    category,
                    value,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    position++
            ));
        }

        return result;
    }

    private PropertyCatalogEntryEntity entry(
            String owner,
            String category,
            String key,
            String textValue,
            String textValue2,
            BigDecimal decimalValue,
            BigDecimal decimalValue2,
            Integer integerValue,
            Integer integerValue2,
            Boolean booleanValue,
            int sortOrder) {

        return new PropertyCatalogEntryEntity(
                owner,
                category,
                key,
                textValue,
                textValue2,
                decimalValue,
                decimalValue2,
                integerValue,
                integerValue2,
                booleanValue,
                sortOrder
        );
    }

    private PropertyCatalog readCatalog(String owner) {

        List<PropertyCatalogEntryEntity> rows =
                catalogEntries
                        .findByOwnerIdOrderByCategoryAscSortOrderAsc(owner);

        Function<String, List<PropertyCatalogEntryEntity>> select =
                category -> rows.stream()
                        .filter(row -> category.equals(row.getCategory()))
                        .toList();

        List<RoomTierDefinition> tiers =
                select.apply("ROOM_TIER")
                        .stream()
                        .map(row -> new RoomTierDefinition(
                                row.getItemKey(),
                                row.getDecimalValue(),
                                row.getDecimalValue2(),
                                zero(row.getIntegerValue()),
                                zero(row.getIntegerValue2()),
                                row.getTextValue()
                        ))
                        .toList();

        Map<String, String> photos = new LinkedHashMap<>();

        for (PropertyCatalogEntryEntity row
                : select.apply("WING_PHOTO")) {

            if (row.getItemKey() != null
                    && row.getTextValue() != null) {

                photos.put(
                        row.getItemKey(),
                        row.getTextValue()
                );
            }
        }

        boolean showWing =
                select.apply("SHOW_HOTEL_WING")
                        .stream()
                        .findFirst()
                        .map(row ->
                                Boolean.TRUE.equals(
                                        row.getBooleanValue()
                                )
                        )
                        .orElse(false);

        List<FolioCategoryDefinition> categories =
                select.apply("FOLIO_CATEGORY")
                        .stream()
                        .map(row -> new FolioCategoryDefinition(
                                row.getItemKey(),
                                row.getTextValue(),
                                row.getTextValue2()
                        ))
                        .toList();

        List<Integer> slabs =
                select.apply("GST_SLAB")
                        .stream()
                        .map(PropertyCatalogEntryEntity::getIntegerValue)
                        .filter(Objects::nonNull)
                        .toList();

        return new PropertyCatalog(
                new ArrayList<>(tiers),
                strings(select.apply("WING")),
                photos,
                showWing,
                strings(select.apply("ROOM_STATUS")),
                strings(select.apply("HOUSEKEEPING")),
                strings(select.apply("ID_TYPE")),
                strings(select.apply("LOYALTY_TIER")),
                strings(select.apply("BOOKING_SOURCE")),
                strings(select.apply("PAYMENT_METHOD")),
                new ArrayList<>(categories),
                strings(select.apply("ATTENDANT")),
                new ArrayList<>(slabs)
        );
    }

    private List<String> strings(
            List<PropertyCatalogEntryEntity> rows) {

        return rows.stream()
                .map(PropertyCatalogEntryEntity::getItemKey)
                .toList();
    }

    // ============================================================
    // AUDIT BASELINE
    // ============================================================

    @Transactional(readOnly = true)
    public AuditBaseline readAuditBaseline() {
        return readBaseline();
    }

    @Transactional
    public void saveAuditBaseline(AuditBaseline baseline) {
        writeBaseline(baseline);
    }

    private void writeBaseline(AuditBaseline value) {

        baselineFolios.deleteAllInBatch();
        baselineReservations.deleteAllInBatch();
        baselineRooms.deleteAllInBatch();

        catalogEntries.deleteByOwnerId(BASELINE_ID);
        catalogEntries.flush();

        baselines.deleteAllInBatch();

        if (value == null) {
            return;
        }

        GstConfig gst = value.gstConfig();

        baselines.save(new AuditBaselineEntity(
                BASELINE_ID,
                value.capturedAt(),
                value.label(),
                value.propertyName(),
                value.propertyGstin(),
                null,
                "INR",
                gst == null ? null : gst.lowSlabMaxInr(),
                gst == null ? null : gst.midSlabMaxInr(),
                gst == null ? 0 : gst.midSlabRatePct(),
                gst == null ? 0 : gst.highSlabRatePct(),
                gst == null ? 0 : gst.diningGstRatePct(),
                gst == null ? 0 : gst.spaGstRatePct()
        ));

        writeCatalog(BASELINE_ID, value.catalog());

        List<BaselineRoomEntity> roomRows =
                safe(value.rooms())
                        .stream()
                        .map(room -> new BaselineRoomEntity(
                                BASELINE_ID,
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
                                room.image(),
                                room.amenities(),
                                room.lastUpdated()
                        ))
                        .toList();

        baselineRooms.saveAll(roomRows);

        List<BaselineReservationEntity> reservationRows =
                safe(value.reservations())
                        .stream()
                        .map(reservation ->
                                new BaselineReservationEntity(
                                        BASELINE_ID,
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
                                        reservation.stage(),
                                        reservation.idVerified(),
                                        reservation.cardOrUpiPreAuth(),
                                        reservation.digitalKeyIssued(),
                                        reservation.digitalKeyCode()
                                )
                        )
                        .toList();

        baselineReservations.saveAll(reservationRows);

        List<BaselineFolioItemEntity> folioRows =
                safe(value.folioItems())
                        .stream()
                        .map(item -> new BaselineFolioItemEntity(
                                BASELINE_ID,
                                item.id(),
                                item.reservationId(),
                                item.category(),
                                item.description(),
                                item.sacCode(),
                                item.quantity(),
                                item.unitPriceInr(),
                                item.amountInr(),
                                item.paymentMethod(),
                                item.createdAt()
                        ))
                        .toList();

        baselineFolios.saveAll(folioRows);
    }

    private AuditBaseline readBaseline() {

        AuditBaselineEntity baseline =
                baselines.findByBaselineKey(BASELINE_ID)
                        .orElse(null);

        if (baseline == null) {
            return null;
        }

        GstConfig gst =
                baseline.getLowSlabMaxInr() == null
                        ? null
                        : new GstConfig(
                        baseline.getLowSlabMaxInr(),
                        baseline.getMidSlabMaxInr(),
                        baseline.getMidSlabRatePct(),
                        baseline.getHighSlabRatePct(),
                        baseline.getDiningGstRatePct(),
                        baseline.getSpaGstRatePct()
                );

        List<Room> baselineRoomModels =
                baselineRooms.findByBaselineId(BASELINE_ID)
                        .stream()
                        .map(row -> new Room(
                                row.getRoomNumber(),
                                row.getFloor(),
                                row.getWing(),
                                row.getTier(),
                                row.getNightlyRateInr(),
                                row.getGstRateOverridePct(),
                                row.getMaxGuests(),
                                row.getSqm(),
                                row.getStatus(),
                                row.getHousekeeping(),
                                row.getAssignedAttendant(),
                                row.getCurrentReservationId(),
                                row.getImage(),
                                row.getAmenities(),
                                row.getLastUpdated()
                        ))
                        .toList();

        List<Reservation> baselineReservationModels =
                baselineReservations.findByBaselineId(BASELINE_ID)
                        .stream()
                        .map(row -> new Reservation(
                                row.getReservationId(),
                                row.getConfirmationCode(),
                                row.getGuestName(),
                                row.getGuestPhone(),
                                row.getGuestEmail(),
                                row.getIdType(),
                                row.getIdLast4(),
                                row.getCompanyGstin(),
                                row.getLoyaltyTier(),
                                row.getSource(),
                                row.getRoomTier(),
                                row.getRoomNumber(),
                                row.getCheckInDate(),
                                row.getCheckOutDate(),
                                row.getNights(),
                                row.getNightlyRateInr(),
                                row.getStage(),
                                row.isIdVerified(),
                                row.isCardOrUpiPreAuth(),
                                row.isDigitalKeyIssued(),
                                row.getDigitalKeyCode()
                        ))
                        .toList();

        List<FolioItem> baselineFolioModels =
                baselineFolios.findByBaselineId(BASELINE_ID)
                        .stream()
                        .map(row -> new FolioItem(
                                row.getItemId(),
                                row.getReservationId(),
                                row.getCategory(),
                                row.getDescription(),
                                row.getSacCode(),
                                row.getQuantity(),
                                row.getUnitPriceInr(),
                                row.getAmountInr(),
                                row.getPaymentMethod(),
                                row.getCreatedAt()
                        ))
                        .toList();

        return new AuditBaseline(
                baseline.getCapturedAt(),
                baseline.getLabel(),
                baseline.getPropertyName(),
                baseline.getPropertyGstin(),
                gst,
                readCatalog(BASELINE_ID),
                baselineRoomModels,
                baselineReservationModels,
                baselineFolioModels
        );
    }

    // ============================================================
    // COUNTS
    // ============================================================

    @Transactional(readOnly = true)
    public long countRooms() {
        return rooms.count();
    }

    @Transactional(readOnly = true)
    public long countReservations() {
        return reservations.count();
    }

    @Transactional(readOnly = true)
    public long countFolios() {
        return folios.count();
    }

    // ============================================================
    // PAGINATION
    // ============================================================

    @Transactional(readOnly = true)
    public <T> PagedResponse<T> pageRecords(
            String collection,
            Class<T> elementType,
            int page,
            int size,
            String search,
            String status) {

        Pageable pageable = PageRequest.of(page, size);

        String normalizedSearch =
                search == null ? "" : search.trim();

        String normalizedStatus =
                status == null
                        ? ""
                        : status.trim().toLowerCase(Locale.ROOT);

        Page<?> result;
        Function<Object, Object> mapper;

        switch (collection) {

            case "rooms" -> {
                result = rooms.search(
                        normalizedSearch,
                        normalizedStatus,
                        pageable
                );
                mapper = e -> toRoom((RoomEntity) e);
            }

            case "reservations" -> {
                result = reservations.search(
                        normalizedSearch,
                        normalizedStatus,
                        pageable
                );
                mapper = e -> toReservation((ReservationEntity) e);
            }

            case "folioItems" -> {
                result = folios.search(
                        normalizedSearch,
                        pageable
                );
                mapper = e -> toFolio((FolioItemEntity) e);
            }

            case "maintenanceAssets" -> {
                result = assets.search(
                        normalizedSearch,
                        normalizedStatus,
                        pageable
                );
                mapper = e -> toAsset((MaintenanceAssetEntity) e);
            }

            case "maintenanceTickets" -> {
                result = tickets.search(
                        normalizedSearch,
                        normalizedStatus,
                        pageable
                );
                mapper = e -> toTicket((MaintenanceTicketEntity) e);
            }

            case "auditLog" -> {
                result = audits.search(
                        normalizedSearch,
                        normalizedStatus,
                        pageable
                );
                mapper = e -> toAudit((AuditLogEntity) e);
            }

            case "nightAudits" -> {
                result = nightAudits.search(
                        normalizedSearch,
                        pageable
                );
                mapper = e -> toNightAudit((NightAuditEntity) e);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported collection: " + collection
            );
        }

        List<T> items = result.getContent()
                .stream()
                .map(mapper)
                .map(elementType::cast)
                .toList();

        return new PagedResponse<>(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    // ============================================================
    // DATABASE-BACKED COLLECTION RETRIEVAL
    // ============================================================

    @Transactional(readOnly = true)
    public List<Room> findAllRooms() {
        return rooms.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toRoom)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Reservation> findAllReservations() {
        return reservations.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toReservation)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FolioItem> findAllFolioItems() {
        return folios.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toFolio)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaintenanceAsset> findAllMaintenanceAssets() {
        return assets.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toAsset)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaintenanceTicket> findAllMaintenanceTickets() {
        return tickets.findAll()
                .stream()
                .map(this::toTicket)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GuestProfile> findAllGuestProfiles() {
        return guests.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toGuest)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogEntry> findAllAuditLogs() {
        return audits.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toAudit)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NightAuditRecord> findAllNightAudits() {
        return nightAudits.findAll()
                .stream()
                .map(HotelTypedPersistenceService::toNightAudit)
                .toList();
    }

    // ============================================================
    // GUEST CRM PAGINATION
    // ============================================================

    @Transactional(readOnly = true)
    public PagedResponse<GuestCrmRecord> pageGuestCrmRecords(
            int page,
            int size,
            String search) {

        Page<GuestProfileEntity> result =
                guests.search(
                        search == null ? "" : search.trim(),
                        PageRequest.of(page, size)
                );

        List<GuestCrmRecord> records =
                result.getContent()
                        .stream()
                        .map(this::buildGuestCrmRecord)
                        .toList();

        return new PagedResponse<>(
                records,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public List<GuestCrmRecord> findAllGuestCrmRecords() {

        return guests.findAll()
                .stream()
                .map(this::buildGuestCrmRecord)
                .sorted(Comparator.comparing(
                        record -> record.profile().guestName(),
                        Comparator.nullsLast(
                                String.CASE_INSENSITIVE_ORDER
                        )
                ))
                .toList();
    }

    private GuestCrmRecord buildGuestCrmRecord(
            GuestProfileEntity entity) {

        GuestProfile profile = toGuest(entity);

        String identityKey =
                profile.identityKey() == null
                        ? ""
                        : profile.identityKey();

        List<ReservationEntity> visitEntities;

        if (identityKey.startsWith("email:")) {

            visitEntities = reservations.findGuestVisits(
                    identityKey.substring("email:".length()),
                    null,
                    null
            );

        } else if (identityKey.startsWith("phone:")) {

            visitEntities = reservations.findGuestVisits(
                    null,
                    profile.guestPhone(),
                    null
            );

        } else {

            visitEntities = reservations.findGuestVisits(
                    null,
                    null,
                    profile.guestName() == null
                            ? null
                            : profile.guestName()
                            .toLowerCase(Locale.ROOT)
            );
        }

        List<Reservation> visits =
                visitEntities.stream()
                        .map(HotelTypedPersistenceService::toReservation)
                        .sorted(Comparator.comparing(
                                Reservation::checkInDate,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        ))
                        .toList();

        int totalNights = visits.stream()
                .mapToInt(Reservation::nights)
                .sum();

        List<String> reservationIds = visits.stream()
                .map(Reservation::id)
                .toList();

        BigDecimal spend = reservationIds.isEmpty()
                ? BigDecimal.ZERO
                : folios.sumPositiveAmountsByReservationIds(
                reservationIds
        );

        return new GuestCrmRecord(
                profile,
                visits,
                totalNights,
                spend == null ? BigDecimal.ZERO : spend
        );
    }
}