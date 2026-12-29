package com.aurelia.hotel.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class HotelModels {

    private HotelModels() {
        // Utility container class.
    }

    private static <T> List<T> mutableList(List<T> source) {
        return source == null
                ? new ArrayList<>()
                : new ArrayList<>(source);
    }

    private static <K, V> Map<K, V> mutableMap(Map<K, V> source) {
        return source == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(source);
    }

    // ============================================================
    // ROOM TIER
    // ============================================================

    public static class RoomTierDefinition {

        private String name;
        private BigDecimal defaultRateInr;
        private BigDecimal rackRateInr;
        private int defaultSqm;
        private int defaultMaxGuests;
        private String image;

        public RoomTierDefinition() {
        }

        public RoomTierDefinition(
                String name,
                BigDecimal defaultRateInr,
                BigDecimal rackRateInr,
                int defaultSqm,
                int defaultMaxGuests,
                String image) {

            this.name = name;
            this.defaultRateInr = defaultRateInr;
            this.rackRateInr = rackRateInr;
            this.defaultSqm = defaultSqm;
            this.defaultMaxGuests = defaultMaxGuests;
            this.image = image;
        }

        public String name() { return name; }
        public String getName() { return name; }
        public void setName(String value) { name = value; }

        public BigDecimal defaultRateInr() { return defaultRateInr; }
        public BigDecimal getDefaultRateInr() { return defaultRateInr; }
        public void setDefaultRateInr(BigDecimal value) { defaultRateInr = value; }

        public BigDecimal rackRateInr() { return rackRateInr; }
        public BigDecimal getRackRateInr() { return rackRateInr; }
        public void setRackRateInr(BigDecimal value) { rackRateInr = value; }

        public int defaultSqm() { return defaultSqm; }
        public int getDefaultSqm() { return defaultSqm; }
        public void setDefaultSqm(int value) { defaultSqm = value; }

        public int defaultMaxGuests() { return defaultMaxGuests; }
        public int getDefaultMaxGuests() { return defaultMaxGuests; }
        public void setDefaultMaxGuests(int value) { defaultMaxGuests = value; }

        public String image() { return image; }
        public String getImage() { return image; }
        public void setImage(String value) { image = value; }
    }

    // ============================================================
    // FOLIO CATEGORY
    // ============================================================

    public static class FolioCategoryDefinition {

        private String name;
        private String sacCode;
        private String type;

        public FolioCategoryDefinition() {
        }

        public FolioCategoryDefinition(
                String name,
                String sacCode,
                String type) {

            this.name = name;
            this.sacCode = sacCode;
            this.type = type;
        }

        public String name() { return name; }
        public String getName() { return name; }
        public void setName(String value) { name = value; }

        public String sacCode() { return sacCode; }
        public String getSacCode() { return sacCode; }
        public void setSacCode(String value) { sacCode = value; }

        public String type() { return type; }
        public String getType() { return type; }
        public void setType(String value) { type = value; }
    }

    // ============================================================
    // PROPERTY CATALOG
    // ============================================================

    public static class PropertyCatalog {

        private List<RoomTierDefinition> roomTiers = new ArrayList<>();
        private List<String> wings = new ArrayList<>();
        private Map<String, String> wingPhotos = new LinkedHashMap<>();
        private boolean showHotelWing;
        private List<String> roomStatuses = new ArrayList<>();
        private List<String> housekeepingStates = new ArrayList<>();
        private List<String> idTypes = new ArrayList<>();
        private List<String> loyaltyTiers = new ArrayList<>();
        private List<String> bookingSources = new ArrayList<>();
        private List<String> paymentMethods = new ArrayList<>();
        private List<FolioCategoryDefinition> folioCategories = new ArrayList<>();
        private List<String> attendants = new ArrayList<>();
        private List<Integer> gstSlabsPct = new ArrayList<>();

        public PropertyCatalog() {
        }

        public PropertyCatalog(
                List<RoomTierDefinition> roomTiers,
                List<String> wings,
                Map<String, String> wingPhotos,
                boolean showHotelWing,
                List<String> roomStatuses,
                List<String> housekeepingStates,
                List<String> idTypes,
                List<String> loyaltyTiers,
                List<String> bookingSources,
                List<String> paymentMethods,
                List<FolioCategoryDefinition> folioCategories,
                List<String> attendants,
                List<Integer> gstSlabsPct) {

            setRoomTiers(roomTiers);
            setWings(wings);
            setWingPhotos(wingPhotos);
            this.showHotelWing = showHotelWing;
            setRoomStatuses(roomStatuses);
            setHousekeepingStates(housekeepingStates);
            setIdTypes(idTypes);
            setLoyaltyTiers(loyaltyTiers);
            setBookingSources(bookingSources);
            setPaymentMethods(paymentMethods);
            setFolioCategories(folioCategories);
            setAttendants(attendants);
            setGstSlabsPct(gstSlabsPct);
        }

        public List<RoomTierDefinition> roomTiers() { return roomTiers; }
        public List<RoomTierDefinition> getRoomTiers() { return roomTiers; }
        public void setRoomTiers(List<RoomTierDefinition> value) {
            roomTiers = mutableList(value);
        }

        public List<String> wings() { return wings; }
        public List<String> getWings() { return wings; }
        public void setWings(List<String> value) {
            wings = mutableList(value);
        }

        public Map<String, String> wingPhotos() { return wingPhotos; }
        public Map<String, String> getWingPhotos() { return wingPhotos; }
        public void setWingPhotos(Map<String, String> value) {
            wingPhotos = mutableMap(value);
        }

        public boolean showHotelWing() { return showHotelWing; }
        public boolean getShowHotelWing() { return showHotelWing; }
        public void setShowHotelWing(boolean value) {
            showHotelWing = value;
        }

        public List<String> roomStatuses() { return roomStatuses; }
        public List<String> getRoomStatuses() { return roomStatuses; }
        public void setRoomStatuses(List<String> value) {
            roomStatuses = mutableList(value);
        }

        public List<String> housekeepingStates() { return housekeepingStates; }
        public List<String> getHousekeepingStates() { return housekeepingStates; }
        public void setHousekeepingStates(List<String> value) {
            housekeepingStates = mutableList(value);
        }

        public List<String> idTypes() { return idTypes; }
        public List<String> getIdTypes() { return idTypes; }
        public void setIdTypes(List<String> value) {
            idTypes = mutableList(value);
        }

        public List<String> loyaltyTiers() { return loyaltyTiers; }
        public List<String> getLoyaltyTiers() { return loyaltyTiers; }
        public void setLoyaltyTiers(List<String> value) {
            loyaltyTiers = mutableList(value);
        }

        public List<String> bookingSources() { return bookingSources; }
        public List<String> getBookingSources() { return bookingSources; }
        public void setBookingSources(List<String> value) {
            bookingSources = mutableList(value);
        }

        public List<String> paymentMethods() { return paymentMethods; }
        public List<String> getPaymentMethods() { return paymentMethods; }
        public void setPaymentMethods(List<String> value) {
            paymentMethods = mutableList(value);
        }

        public List<FolioCategoryDefinition> folioCategories() {
            return folioCategories;
        }
        public List<FolioCategoryDefinition> getFolioCategories() {
            return folioCategories;
        }
        public void setFolioCategories(List<FolioCategoryDefinition> value) {
            folioCategories = mutableList(value);
        }

        public List<String> attendants() { return attendants; }
        public List<String> getAttendants() { return attendants; }
        public void setAttendants(List<String> value) {
            attendants = mutableList(value);
        }

        public List<Integer> gstSlabsPct() { return gstSlabsPct; }
        public List<Integer> getGstSlabsPct() { return gstSlabsPct; }
        public void setGstSlabsPct(List<Integer> value) {
            gstSlabsPct = mutableList(value);
        }
    }

    // ============================================================
    // GST CONFIGURATION
    // ============================================================

    public static class GstConfig {

        private BigDecimal lowSlabMaxInr;
        private BigDecimal midSlabMaxInr;
        private int midSlabRatePct;
        private int highSlabRatePct;
        private int diningGstRatePct;
        private int spaGstRatePct;

        public GstConfig() {
        }

        public GstConfig(
                BigDecimal lowSlabMaxInr,
                BigDecimal midSlabMaxInr,
                int midSlabRatePct,
                int highSlabRatePct,
                int diningGstRatePct,
                int spaGstRatePct) {

            this.lowSlabMaxInr = lowSlabMaxInr;
            this.midSlabMaxInr = midSlabMaxInr;
            this.midSlabRatePct = midSlabRatePct;
            this.highSlabRatePct = highSlabRatePct;
            this.diningGstRatePct = diningGstRatePct;
            this.spaGstRatePct = spaGstRatePct;
        }

        public BigDecimal lowSlabMaxInr() { return lowSlabMaxInr; }
        public BigDecimal getLowSlabMaxInr() { return lowSlabMaxInr; }
        public void setLowSlabMaxInr(BigDecimal value) { lowSlabMaxInr = value; }

        public BigDecimal midSlabMaxInr() { return midSlabMaxInr; }
        public BigDecimal getMidSlabMaxInr() { return midSlabMaxInr; }
        public void setMidSlabMaxInr(BigDecimal value) { midSlabMaxInr = value; }

        public int midSlabRatePct() { return midSlabRatePct; }
        public int getMidSlabRatePct() { return midSlabRatePct; }
        public void setMidSlabRatePct(int value) { midSlabRatePct = value; }

        public int highSlabRatePct() { return highSlabRatePct; }
        public int getHighSlabRatePct() { return highSlabRatePct; }
        public void setHighSlabRatePct(int value) { highSlabRatePct = value; }

        public int diningGstRatePct() { return diningGstRatePct; }
        public int getDiningGstRatePct() { return diningGstRatePct; }
        public void setDiningGstRatePct(int value) { diningGstRatePct = value; }

        public int spaGstRatePct() { return spaGstRatePct; }
        public int getSpaGstRatePct() { return spaGstRatePct; }
        public void setSpaGstRatePct(int value) { spaGstRatePct = value; }
    }

    // ============================================================
    // ROOM
    // ============================================================

    public static class Room {

        private String number;
        private int floor;
        private String wing;
        private String tier;
        private BigDecimal nightlyRateInr;
        private Integer gstRateOverridePct;
        private int maxGuests;
        private int sqm;
        private String status;
        private String housekeeping;
        private String assignedAttendant;
        private String currentReservationId;
        private String image;
        private List<String> amenities = new ArrayList<>();
        private Instant lastUpdated;

        public Room() {
        }

        public Room(
                String number,
                int floor,
                String wing,
                String tier,
                BigDecimal nightlyRateInr,
                Integer gstRateOverridePct,
                int maxGuests,
                int sqm,
                String status,
                String housekeeping,
                String assignedAttendant,
                String currentReservationId,
                String image,
                List<String> amenities,
                Instant lastUpdated) {

            this.number = number;
            this.floor = floor;
            this.wing = wing;
            this.tier = tier;
            this.nightlyRateInr = nightlyRateInr;
            this.gstRateOverridePct = gstRateOverridePct;
            this.maxGuests = maxGuests;
            this.sqm = sqm;
            this.status = status;
            this.housekeeping = housekeeping;
            this.assignedAttendant = assignedAttendant;
            this.currentReservationId = currentReservationId;
            this.image = image;
            setAmenities(amenities);
            this.lastUpdated = lastUpdated;
        }

        public String number() { return number; }
        public String getNumber() { return number; }
        public void setNumber(String value) { number = value; }

        public int floor() { return floor; }
        public int getFloor() { return floor; }
        public void setFloor(int value) { floor = value; }

        public String wing() { return wing; }
        public String getWing() { return wing; }
        public void setWing(String value) { wing = value; }

        public String tier() { return tier; }
        public String getTier() { return tier; }
        public void setTier(String value) { tier = value; }

        public BigDecimal nightlyRateInr() { return nightlyRateInr; }
        public BigDecimal getNightlyRateInr() { return nightlyRateInr; }
        public void setNightlyRateInr(BigDecimal value) {
            nightlyRateInr = value;
        }

        public Integer gstRateOverridePct() { return gstRateOverridePct; }
        public Integer getGstRateOverridePct() { return gstRateOverridePct; }
        public void setGstRateOverridePct(Integer value) {
            gstRateOverridePct = value;
        }

        public int maxGuests() { return maxGuests; }
        public int getMaxGuests() { return maxGuests; }
        public void setMaxGuests(int value) { maxGuests = value; }

        public int sqm() { return sqm; }
        public int getSqm() { return sqm; }
        public void setSqm(int value) { sqm = value; }

        public String status() { return status; }
        public String getStatus() { return status; }
        public void setStatus(String value) { status = value; }

        public String housekeeping() { return housekeeping; }
        public String getHousekeeping() { return housekeeping; }
        public void setHousekeeping(String value) { housekeeping = value; }

        public String assignedAttendant() { return assignedAttendant; }
        public String getAssignedAttendant() { return assignedAttendant; }
        public void setAssignedAttendant(String value) {
            assignedAttendant = value;
        }

        public String currentReservationId() { return currentReservationId; }
        public String getCurrentReservationId() { return currentReservationId; }
        public void setCurrentReservationId(String value) {
            currentReservationId = value;
        }

        public String image() { return image; }
        public String getImage() { return image; }
        public void setImage(String value) { image = value; }

        public List<String> amenities() { return amenities; }
        public List<String> getAmenities() { return amenities; }
        public void setAmenities(List<String> value) {
            amenities = mutableList(value);
        }

        public Instant lastUpdated() { return lastUpdated; }
        public Instant getLastUpdated() { return lastUpdated; }
        public void setLastUpdated(Instant value) { lastUpdated = value; }
    }

    // ============================================================
    // RESERVATION
    // ============================================================

    public static class Reservation {

        // External reservation identifier.
        // PostgreSQL Long primary key remains in ReservationEntity.
        private String id;

        private String confirmationCode;
        private String guestName;
        private String guestPhone;
        private String guestEmail;
        private String idType;
        private String idLast4;
        private String companyGstin;
        private String loyaltyTier;
        private String source;
        private String roomTier;
        private String roomNumber;
        private String checkInDate;
        private String checkOutDate;
        private int nights;
        private BigDecimal nightlyRateInr;
        private String stage;
        private boolean idVerified;
        private boolean cardOrUpiPreAuth;
        private boolean digitalKeyIssued;
        private String digitalKeyCode;
        private boolean checkedOut;
        private Instant checkedOutAt;
        private String checkoutPaymentMethod;
        private Boolean digitalKeyDisabled;

        public Reservation() {
        }

        public Reservation(
                String id,
                String confirmationCode,
                String guestName,
                String guestPhone,
                String guestEmail,
                String idType,
                String idLast4,
                String companyGstin,
                String loyaltyTier,
                String source,
                String roomTier,
                String roomNumber,
                String checkInDate,
                String checkOutDate,
                int nights,
                BigDecimal nightlyRateInr,
                String stage,
                boolean idVerified,
                boolean cardOrUpiPreAuth,
                boolean digitalKeyIssued,
                String digitalKeyCode,
                boolean checkedOut,
                Instant checkedOutAt,
                String checkoutPaymentMethod,
                Boolean digitalKeyDisabled) {

            this.id = id;
            this.confirmationCode = confirmationCode;
            this.guestName = guestName;
            this.guestPhone = guestPhone;
            this.guestEmail = guestEmail;
            this.idType = idType;
            this.idLast4 = idLast4;
            this.companyGstin = companyGstin;
            this.loyaltyTier = loyaltyTier;
            this.source = source;
            this.roomTier = roomTier;
            this.roomNumber = roomNumber;
            this.checkInDate = checkInDate;
            this.checkOutDate = checkOutDate;
            this.nights = nights;
            this.nightlyRateInr = nightlyRateInr;
            this.stage = stage;
            this.idVerified = idVerified;
            this.cardOrUpiPreAuth = cardOrUpiPreAuth;
            this.digitalKeyIssued = digitalKeyIssued;
            this.digitalKeyCode = digitalKeyCode;
            this.checkedOut = checkedOut;
            this.checkedOutAt = checkedOutAt;
            this.checkoutPaymentMethod = checkoutPaymentMethod;
            this.digitalKeyDisabled = digitalKeyDisabled;
        }

        // Backward-compatible constructor.
        public Reservation(
                String id,
                String confirmationCode,
                String guestName,
                String guestPhone,
                String guestEmail,
                String idType,
                String idLast4,
                String companyGstin,
                String loyaltyTier,
                String source,
                String roomTier,
                String roomNumber,
                String checkInDate,
                String checkOutDate,
                int nights,
                BigDecimal nightlyRateInr,
                String stage,
                boolean idVerified,
                boolean cardOrUpiPreAuth,
                boolean digitalKeyIssued,
                String digitalKeyCode) {

            this(
                    id,
                    confirmationCode,
                    guestName,
                    guestPhone,
                    guestEmail,
                    idType,
                    idLast4,
                    companyGstin,
                    loyaltyTier,
                    source,
                    roomTier,
                    roomNumber,
                    checkInDate,
                    checkOutDate,
                    nights,
                    nightlyRateInr,
                    stage,
                    idVerified,
                    cardOrUpiPreAuth,
                    digitalKeyIssued,
                    digitalKeyCode,
                    false,
                    null,
                    null,
                    null
            );
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public String confirmationCode() { return confirmationCode; }
        public String getConfirmationCode() { return confirmationCode; }
        public void setConfirmationCode(String value) {
            confirmationCode = value;
        }

        public String guestName() { return guestName; }
        public String getGuestName() { return guestName; }
        public void setGuestName(String value) { guestName = value; }

        public String guestPhone() { return guestPhone; }
        public String getGuestPhone() { return guestPhone; }
        public void setGuestPhone(String value) { guestPhone = value; }

        public String guestEmail() { return guestEmail; }
        public String getGuestEmail() { return guestEmail; }
        public void setGuestEmail(String value) { guestEmail = value; }

        public String idType() { return idType; }
        public String getIdType() { return idType; }
        public void setIdType(String value) { idType = value; }

        public String idLast4() { return idLast4; }
        public String getIdLast4() { return idLast4; }
        public void setIdLast4(String value) { idLast4 = value; }

        public String companyGstin() { return companyGstin; }
        public String getCompanyGstin() { return companyGstin; }
        public void setCompanyGstin(String value) { companyGstin = value; }

        public String loyaltyTier() { return loyaltyTier; }
        public String getLoyaltyTier() { return loyaltyTier; }
        public void setLoyaltyTier(String value) { loyaltyTier = value; }

        public String source() { return source; }
        public String getSource() { return source; }
        public void setSource(String value) { source = value; }

        public String roomTier() { return roomTier; }
        public String getRoomTier() { return roomTier; }
        public void setRoomTier(String value) { roomTier = value; }

        public String roomNumber() { return roomNumber; }
        public String getRoomNumber() { return roomNumber; }
        public void setRoomNumber(String value) { roomNumber = value; }

        public String checkInDate() { return checkInDate; }
        public String getCheckInDate() { return checkInDate; }
        public void setCheckInDate(String value) { checkInDate = value; }

        public String checkOutDate() { return checkOutDate; }
        public String getCheckOutDate() { return checkOutDate; }
        public void setCheckOutDate(String value) { checkOutDate = value; }

        public int nights() { return nights; }
        public int getNights() { return nights; }
        public void setNights(int value) { nights = value; }

        public BigDecimal nightlyRateInr() { return nightlyRateInr; }
        public BigDecimal getNightlyRateInr() { return nightlyRateInr; }
        public void setNightlyRateInr(BigDecimal value) {
            nightlyRateInr = value;
        }

        public String stage() { return stage; }
        public String getStage() { return stage; }
        public void setStage(String value) { stage = value; }

        public boolean idVerified() { return idVerified; }
        public boolean getIdVerified() { return idVerified; }
        public void setIdVerified(boolean value) { idVerified = value; }

        public boolean cardOrUpiPreAuth() { return cardOrUpiPreAuth; }
        public boolean getCardOrUpiPreAuth() { return cardOrUpiPreAuth; }
        public void setCardOrUpiPreAuth(boolean value) {
            cardOrUpiPreAuth = value;
        }

        public boolean digitalKeyIssued() { return digitalKeyIssued; }
        public boolean getDigitalKeyIssued() { return digitalKeyIssued; }
        public void setDigitalKeyIssued(boolean value) {
            digitalKeyIssued = value;
        }

        public String digitalKeyCode() { return digitalKeyCode; }
        public String getDigitalKeyCode() { return digitalKeyCode; }
        public void setDigitalKeyCode(String value) { digitalKeyCode = value; }

        public boolean checkedOut() { return checkedOut; }
        public boolean getCheckedOut() { return checkedOut; }
        public void setCheckedOut(boolean value) { checkedOut = value; }

        public Instant checkedOutAt() { return checkedOutAt; }
        public Instant getCheckedOutAt() { return checkedOutAt; }
        public void setCheckedOutAt(Instant value) { checkedOutAt = value; }

        public String checkoutPaymentMethod() { return checkoutPaymentMethod; }
        public String getCheckoutPaymentMethod() { return checkoutPaymentMethod; }
        public void setCheckoutPaymentMethod(String value) {
            checkoutPaymentMethod = value;
        }

        public Boolean digitalKeyDisabled() { return digitalKeyDisabled; }
        public Boolean getDigitalKeyDisabled() { return digitalKeyDisabled; }
        public void setDigitalKeyDisabled(Boolean value) {
            digitalKeyDisabled = value;
        }
    }

    // ============================================================
    // FOLIO ITEM
    // ============================================================

    public static class FolioItem {

        private String id;
        private String reservationId;
        private String category;
        private String description;
        private String sacCode;
        private int quantity;
        private BigDecimal unitPriceInr;
        private BigDecimal amountInr;
        private String paymentMethod;
        private Instant createdAt;

        public FolioItem() {
        }

        public FolioItem(
                String id,
                String reservationId,
                String category,
                String description,
                String sacCode,
                int quantity,
                BigDecimal unitPriceInr,
                BigDecimal amountInr,
                String paymentMethod,
                Instant createdAt) {

            this.id = id;
            this.reservationId = reservationId;
            this.category = category;
            this.description = description;
            this.sacCode = sacCode;
            this.quantity = quantity;
            this.unitPriceInr = unitPriceInr;
            this.amountInr = amountInr;
            this.paymentMethod = paymentMethod;
            this.createdAt = createdAt;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public String reservationId() { return reservationId; }
        public String getReservationId() { return reservationId; }
        public void setReservationId(String value) { reservationId = value; }

        public String category() { return category; }
        public String getCategory() { return category; }
        public void setCategory(String value) { category = value; }

        public String description() { return description; }
        public String getDescription() { return description; }
        public void setDescription(String value) { description = value; }

        public String sacCode() { return sacCode; }
        public String getSacCode() { return sacCode; }
        public void setSacCode(String value) { sacCode = value; }

        public int quantity() { return quantity; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int value) { quantity = value; }

        public BigDecimal unitPriceInr() { return unitPriceInr; }
        public BigDecimal getUnitPriceInr() { return unitPriceInr; }
        public void setUnitPriceInr(BigDecimal value) { unitPriceInr = value; }

        public BigDecimal amountInr() { return amountInr; }
        public BigDecimal getAmountInr() { return amountInr; }
        public void setAmountInr(BigDecimal value) { amountInr = value; }

        public String paymentMethod() { return paymentMethod; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String value) { paymentMethod = value; }

        public Instant createdAt() { return createdAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant value) { createdAt = value; }
    }

    // ============================================================
    // AUDIT BASELINE
    // ============================================================

    public static class AuditBaseline {

        private Instant capturedAt;
        private String label;
        private String propertyName;
        private String propertyGstin;
        private GstConfig gstConfig;
        private PropertyCatalog catalog;
        private List<Room> rooms = new ArrayList<>();
        private List<Reservation> reservations = new ArrayList<>();
        private List<FolioItem> folioItems = new ArrayList<>();

        public AuditBaseline() {
        }

        public AuditBaseline(
                Instant capturedAt,
                String label,
                String propertyName,
                String propertyGstin,
                GstConfig gstConfig,
                PropertyCatalog catalog,
                List<Room> rooms,
                List<Reservation> reservations,
                List<FolioItem> folioItems) {

            this.capturedAt = capturedAt;
            this.label = label;
            this.propertyName = propertyName;
            this.propertyGstin = propertyGstin;
            this.gstConfig = gstConfig;
            this.catalog = catalog;
            setRooms(rooms);
            setReservations(reservations);
            setFolioItems(folioItems);
        }

        public Instant capturedAt() { return capturedAt; }
        public Instant getCapturedAt() { return capturedAt; }
        public void setCapturedAt(Instant value) { capturedAt = value; }

        public String label() { return label; }
        public String getLabel() { return label; }
        public void setLabel(String value) { label = value; }

        public String propertyName() { return propertyName; }
        public String getPropertyName() { return propertyName; }
        public void setPropertyName(String value) { propertyName = value; }

        public String propertyGstin() { return propertyGstin; }
        public String getPropertyGstin() { return propertyGstin; }
        public void setPropertyGstin(String value) { propertyGstin = value; }

        public GstConfig gstConfig() { return gstConfig; }
        public GstConfig getGstConfig() { return gstConfig; }
        public void setGstConfig(GstConfig value) { gstConfig = value; }

        public PropertyCatalog catalog() { return catalog; }
        public PropertyCatalog getCatalog() { return catalog; }
        public void setCatalog(PropertyCatalog value) { catalog = value; }

        public List<Room> rooms() { return rooms; }
        public List<Room> getRooms() { return rooms; }
        public void setRooms(List<Room> value) { rooms = mutableList(value); }

        public List<Reservation> reservations() { return reservations; }
        public List<Reservation> getReservations() { return reservations; }
        public void setReservations(List<Reservation> value) {
            reservations = mutableList(value);
        }

        public List<FolioItem> folioItems() { return folioItems; }
        public List<FolioItem> getFolioItems() { return folioItems; }
        public void setFolioItems(List<FolioItem> value) {
            folioItems = mutableList(value);
        }
    }

    // ============================================================
    // MAINTENANCE ASSET
    // ============================================================

    public static class MaintenanceAsset {

        private String id;
        private String name;
        private String category;
        private String roomNumber;
        private String status;
        private String notes;
        private Instant createdAt;
        private Instant updatedAt;

        public MaintenanceAsset() {
        }

        public MaintenanceAsset(
                String id,
                String name,
                String category,
                String roomNumber,
                String status,
                String notes,
                Instant createdAt,
                Instant updatedAt) {

            this.id = id;
            this.name = name;
            this.category = category;
            this.roomNumber = roomNumber;
            this.status = status;
            this.notes = notes;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public String name() { return name; }
        public String getName() { return name; }
        public void setName(String value) { name = value; }

        public String category() { return category; }
        public String getCategory() { return category; }
        public void setCategory(String value) { category = value; }

        public String roomNumber() { return roomNumber; }
        public String getRoomNumber() { return roomNumber; }
        public void setRoomNumber(String value) { roomNumber = value; }

        public String status() { return status; }
        public String getStatus() { return status; }
        public void setStatus(String value) { status = value; }

        public String notes() { return notes; }
        public String getNotes() { return notes; }
        public void setNotes(String value) { notes = value; }

        public Instant createdAt() { return createdAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant value) { createdAt = value; }

        public Instant updatedAt() { return updatedAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant value) { updatedAt = value; }
    }

    // ============================================================
    // MAINTENANCE TICKET
    // ============================================================

    public static class MaintenanceTicket {

        private String id;
        private String roomNumber;
        private String assetId;
        private String assetName;
        private String title;
        private String description;
        private String priority;
        private String status;
        private String assignedTo;
        private Instant openedAt;
        private Instant completedAt;

        public MaintenanceTicket() {
        }

        public MaintenanceTicket(
                String id,
                String roomNumber,
                String assetId,
                String assetName,
                String title,
                String description,
                String priority,
                String status,
                String assignedTo,
                Instant openedAt,
                Instant completedAt) {

            this.id = id;
            this.roomNumber = roomNumber;
            this.assetId = assetId;
            this.assetName = assetName;
            this.title = title;
            this.description = description;
            this.priority = priority;
            this.status = status;
            this.assignedTo = assignedTo;
            this.openedAt = openedAt;
            this.completedAt = completedAt;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public String roomNumber() { return roomNumber; }
        public String getRoomNumber() { return roomNumber; }
        public void setRoomNumber(String value) { roomNumber = value; }

        public String assetId() { return assetId; }
        public String getAssetId() { return assetId; }
        public void setAssetId(String value) { assetId = value; }

        public String assetName() { return assetName; }
        public String getAssetName() { return assetName; }
        public void setAssetName(String value) { assetName = value; }

        public String title() { return title; }
        public String getTitle() { return title; }
        public void setTitle(String value) { title = value; }

        public String description() { return description; }
        public String getDescription() { return description; }
        public void setDescription(String value) { description = value; }

        public String priority() { return priority; }
        public String getPriority() { return priority; }
        public void setPriority(String value) { priority = value; }

        public String status() { return status; }
        public String getStatus() { return status; }
        public void setStatus(String value) { status = value; }

        public String assignedTo() { return assignedTo; }
        public String getAssignedTo() { return assignedTo; }
        public void setAssignedTo(String value) { assignedTo = value; }

        public Instant openedAt() { return openedAt; }
        public Instant getOpenedAt() { return openedAt; }
        public void setOpenedAt(Instant value) { openedAt = value; }

        public Instant completedAt() { return completedAt; }
        public Instant getCompletedAt() { return completedAt; }
        public void setCompletedAt(Instant value) { completedAt = value; }
    }

    // ============================================================
    // GUEST PROFILE
    // ============================================================

    public static class GuestProfile {

        private String id;
        private String identityKey;
        private String guestName;
        private String guestPhone;
        private String guestEmail;
        private String loyaltyTier;
        private List<String> preferences = new ArrayList<>();
        private String notes;
        private Instant createdAt;
        private Instant updatedAt;

        public GuestProfile() {
        }

        public GuestProfile(
                String id,
                String identityKey,
                String guestName,
                String guestPhone,
                String guestEmail,
                String loyaltyTier,
                List<String> preferences,
                String notes,
                Instant createdAt,
                Instant updatedAt) {

            this.id = id;
            this.identityKey = identityKey;
            this.guestName = guestName;
            this.guestPhone = guestPhone;
            this.guestEmail = guestEmail;
            this.loyaltyTier = loyaltyTier;
            setPreferences(preferences);
            this.notes = notes;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public String identityKey() { return identityKey; }
        public String getIdentityKey() { return identityKey; }
        public void setIdentityKey(String value) { identityKey = value; }

        public String guestName() { return guestName; }
        public String getGuestName() { return guestName; }
        public void setGuestName(String value) { guestName = value; }

        public String guestPhone() { return guestPhone; }
        public String getGuestPhone() { return guestPhone; }
        public void setGuestPhone(String value) { guestPhone = value; }

        public String guestEmail() { return guestEmail; }
        public String getGuestEmail() { return guestEmail; }
        public void setGuestEmail(String value) { guestEmail = value; }

        public String loyaltyTier() { return loyaltyTier; }
        public String getLoyaltyTier() { return loyaltyTier; }
        public void setLoyaltyTier(String value) { loyaltyTier = value; }

        public List<String> preferences() { return preferences; }
        public List<String> getPreferences() { return preferences; }
        public void setPreferences(List<String> value) {
            preferences = mutableList(value);
        }

        public String notes() { return notes; }
        public String getNotes() { return notes; }
        public void setNotes(String value) { notes = value; }

        public Instant createdAt() { return createdAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant value) { createdAt = value; }

        public Instant updatedAt() { return updatedAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant value) { updatedAt = value; }
    }

    // ============================================================
    // GUEST CRM RECORD
    // ============================================================

    public static class GuestCrmRecord {

        private GuestProfile profile;
        private List<Reservation> visits = new ArrayList<>();
        private int totalNights;
        private BigDecimal totalSpendInr;

        public GuestCrmRecord() {
        }

        public GuestCrmRecord(
                GuestProfile profile,
                List<Reservation> visits,
                int totalNights,
                BigDecimal totalSpendInr) {

            this.profile = profile;
            setVisits(visits);
            this.totalNights = totalNights;
            this.totalSpendInr = totalSpendInr;
        }

        public GuestProfile profile() { return profile; }
        public GuestProfile getProfile() { return profile; }
        public void setProfile(GuestProfile value) { profile = value; }

        public List<Reservation> visits() { return visits; }
        public List<Reservation> getVisits() { return visits; }
        public void setVisits(List<Reservation> value) {
            visits = mutableList(value);
        }

        public int totalNights() { return totalNights; }
        public int getTotalNights() { return totalNights; }
        public void setTotalNights(int value) { totalNights = value; }

        public BigDecimal totalSpendInr() { return totalSpendInr; }
        public BigDecimal getTotalSpendInr() { return totalSpendInr; }
        public void setTotalSpendInr(BigDecimal value) { totalSpendInr = value; }
    }

    // ============================================================
    // AUDIT LOG
    // ============================================================

    public static class AuditLogEntry {

        private String id;
        private Instant timestamp;
        private String actor;
        private String category;
        private String action;
        private String summary;
        private String entityId;

        public AuditLogEntry() {
        }

        public AuditLogEntry(
                String id,
                Instant timestamp,
                String actor,
                String category,
                String action,
                String summary,
                String entityId) {

            this.id = id;
            this.timestamp = timestamp;
            this.actor = actor;
            this.category = category;
            this.action = action;
            this.summary = summary;
            this.entityId = entityId;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public Instant timestamp() { return timestamp; }
        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant value) { timestamp = value; }

        public String actor() { return actor; }
        public String getActor() { return actor; }
        public void setActor(String value) { actor = value; }

        public String category() { return category; }
        public String getCategory() { return category; }
        public void setCategory(String value) { category = value; }

        public String action() { return action; }
        public String getAction() { return action; }
        public void setAction(String value) { action = value; }

        public String summary() { return summary; }
        public String getSummary() { return summary; }
        public void setSummary(String value) { summary = value; }

        public String entityId() { return entityId; }
        public String getEntityId() { return entityId; }
        public void setEntityId(String value) { entityId = value; }
    }

    // ============================================================
    // NIGHT AUDIT
    // ============================================================

    public static class NightAuditRecord {

        private String id;
        private LocalDate businessDate;
        private Instant runAt;
        private String runBy;
        private int arrivals;
        private int departures;
        private int inHouseGuests;
        private int dirtyRooms;
        private int openMaintenanceTickets;
        private BigDecimal outstandingBalanceInr;

        public NightAuditRecord() {
        }

        public NightAuditRecord(
                String id,
                LocalDate businessDate,
                Instant runAt,
                String runBy,
                int arrivals,
                int departures,
                int inHouseGuests,
                int dirtyRooms,
                int openMaintenanceTickets,
                BigDecimal outstandingBalanceInr) {

            this.id = id;
            this.businessDate = businessDate;
            this.runAt = runAt;
            this.runBy = runBy;
            this.arrivals = arrivals;
            this.departures = departures;
            this.inHouseGuests = inHouseGuests;
            this.dirtyRooms = dirtyRooms;
            this.openMaintenanceTickets = openMaintenanceTickets;
            this.outstandingBalanceInr = outstandingBalanceInr;
        }

        public String id() { return id; }
        public String getId() { return id; }
        public void setId(String value) { id = value; }

        public LocalDate businessDate() { return businessDate; }
        public LocalDate getBusinessDate() { return businessDate; }
        public void setBusinessDate(LocalDate value) { businessDate = value; }

        public Instant runAt() { return runAt; }
        public Instant getRunAt() { return runAt; }
        public void setRunAt(Instant value) { runAt = value; }

        public String runBy() { return runBy; }
        public String getRunBy() { return runBy; }
        public void setRunBy(String value) { runBy = value; }

        public int arrivals() { return arrivals; }
        public int getArrivals() { return arrivals; }
        public void setArrivals(int value) { arrivals = value; }

        public int departures() { return departures; }
        public int getDepartures() { return departures; }
        public void setDepartures(int value) { departures = value; }

        public int inHouseGuests() { return inHouseGuests; }
        public int getInHouseGuests() { return inHouseGuests; }
        public void setInHouseGuests(int value) { inHouseGuests = value; }

        public int dirtyRooms() { return dirtyRooms; }
        public int getDirtyRooms() { return dirtyRooms; }
        public void setDirtyRooms(int value) { dirtyRooms = value; }

        public int openMaintenanceTickets() { return openMaintenanceTickets; }
        public int getOpenMaintenanceTickets() { return openMaintenanceTickets; }
        public void setOpenMaintenanceTickets(int value) {
            openMaintenanceTickets = value;
        }

        public BigDecimal outstandingBalanceInr() {
            return outstandingBalanceInr;
        }
        public BigDecimal getOutstandingBalanceInr() {
            return outstandingBalanceInr;
        }
        public void setOutstandingBalanceInr(BigDecimal value) {
            outstandingBalanceInr = value;
        }
    }

    // ============================================================
    // ROLES AND PERMISSIONS
    // ============================================================

    public static class RoleDefinition {

        private String name;
        private List<String> permissions = new ArrayList<>();

        public RoleDefinition() {
        }

        public RoleDefinition(String name, List<String> permissions) {
            this.name = name;
            setPermissions(permissions);
        }

        public String name() { return name; }
        public String getName() { return name; }
        public void setName(String value) { name = value; }

        public List<String> permissions() { return permissions; }
        public List<String> getPermissions() { return permissions; }
        public void setPermissions(List<String> value) {
            permissions = mutableList(value);
        }
    }

    public static class PermissionDefinition {

        private String key;
        private String label;
        private String description;

        public PermissionDefinition() {
        }

        public PermissionDefinition(
                String key,
                String label,
                String description) {

            this.key = key;
            this.label = label;
            this.description = description;
        }

        public String key() { return key; }
        public String getKey() { return key; }
        public void setKey(String value) { key = value; }

        public String label() { return label; }
        public String getLabel() { return label; }
        public void setLabel(String value) { label = value; }

        public String description() { return description; }
        public String getDescription() { return description; }
        public void setDescription(String value) { description = value; }
    }

    // ============================================================
    // PROPERTY SNAPSHOT
    // ============================================================

    public static class PropertySnapshot {

        private String propertyName;
        private String propertyGstin;
        private String propertyAddress;
        private GstConfig gstConfig;
        private PropertyCatalog catalog;
        private String currency;
        private List<Room> rooms = new ArrayList<>();
        private List<Reservation> reservations = new ArrayList<>();
        private List<FolioItem> folioItems = new ArrayList<>();
        private AuditBaseline auditBaseline;
        private Instant serverTime;

        public PropertySnapshot() {
        }

        public PropertySnapshot(
                String propertyName,
                String propertyGstin,
                String propertyAddress,
                GstConfig gstConfig,
                PropertyCatalog catalog,
                String currency,
                List<Room> rooms,
                List<Reservation> reservations,
                List<FolioItem> folioItems,
                AuditBaseline auditBaseline,
                Instant serverTime) {

            this.propertyName = propertyName;
            this.propertyGstin = propertyGstin;
            this.propertyAddress = propertyAddress;
            this.gstConfig = gstConfig;
            this.catalog = catalog;
            this.currency = currency;
            setRooms(rooms);
            setReservations(reservations);
            setFolioItems(folioItems);
            this.auditBaseline = auditBaseline;
            this.serverTime = serverTime;
        }

        public String propertyName() { return propertyName; }
        public String getPropertyName() { return propertyName; }
        public void setPropertyName(String value) { propertyName = value; }

        public String propertyGstin() { return propertyGstin; }
        public String getPropertyGstin() { return propertyGstin; }
        public void setPropertyGstin(String value) { propertyGstin = value; }

        public String propertyAddress() { return propertyAddress; }
        public String getPropertyAddress() { return propertyAddress; }
        public void setPropertyAddress(String value) { propertyAddress = value; }

        public GstConfig gstConfig() { return gstConfig; }
        public GstConfig getGstConfig() { return gstConfig; }
        public void setGstConfig(GstConfig value) { gstConfig = value; }

        public PropertyCatalog catalog() { return catalog; }
        public PropertyCatalog getCatalog() { return catalog; }
        public void setCatalog(PropertyCatalog value) { catalog = value; }

        public String currency() { return currency; }
        public String getCurrency() { return currency; }
        public void setCurrency(String value) { currency = value; }

        public List<Room> rooms() { return rooms; }
        public List<Room> getRooms() { return rooms; }
        public void setRooms(List<Room> value) { rooms = mutableList(value); }

        public List<Reservation> reservations() { return reservations; }
        public List<Reservation> getReservations() { return reservations; }
        public void setReservations(List<Reservation> value) {
            reservations = mutableList(value);
        }

        public List<FolioItem> folioItems() { return folioItems; }
        public List<FolioItem> getFolioItems() { return folioItems; }
        public void setFolioItems(List<FolioItem> value) {
            folioItems = mutableList(value);
        }

        public AuditBaseline auditBaseline() { return auditBaseline; }
        public AuditBaseline getAuditBaseline() { return auditBaseline; }
        public void setAuditBaseline(AuditBaseline value) {
            auditBaseline = value;
        }

        public Instant serverTime() { return serverTime; }
        public Instant getServerTime() { return serverTime; }
        public void setServerTime(Instant value) { serverTime = value; }
    }

    // ============================================================
    // PROPERTY SUMMARY
    // ============================================================

    public static class PropertySummary {

        private String propertyName;
        private String propertyGstin;
        private String propertyAddress;
        private GstConfig gstConfig;
        private PropertyCatalog catalog;
        private String currency;
        private long roomCount;
        private long reservationCount;
        private long folioItemCount;
        private Instant serverTime;

        public PropertySummary() {
        }

        public PropertySummary(
                String propertyName,
                String propertyGstin,
                String propertyAddress,
                GstConfig gstConfig,
                PropertyCatalog catalog,
                String currency,
                long roomCount,
                long reservationCount,
                long folioItemCount,
                Instant serverTime) {

            this.propertyName = propertyName;
            this.propertyGstin = propertyGstin;
            this.propertyAddress = propertyAddress;
            this.gstConfig = gstConfig;
            this.catalog = catalog;
            this.currency = currency;
            this.roomCount = roomCount;
            this.reservationCount = reservationCount;
            this.folioItemCount = folioItemCount;
            this.serverTime = serverTime;
        }

        public String propertyName() { return propertyName; }
        public String getPropertyName() { return propertyName; }
        public void setPropertyName(String value) { propertyName = value; }

        public String propertyGstin() { return propertyGstin; }
        public String getPropertyGstin() { return propertyGstin; }
        public void setPropertyGstin(String value) { propertyGstin = value; }

        public String propertyAddress() { return propertyAddress; }
        public String getPropertyAddress() { return propertyAddress; }
        public void setPropertyAddress(String value) { propertyAddress = value; }

        public GstConfig gstConfig() { return gstConfig; }
        public GstConfig getGstConfig() { return gstConfig; }
        public void setGstConfig(GstConfig value) { gstConfig = value; }

        public PropertyCatalog catalog() { return catalog; }
        public PropertyCatalog getCatalog() { return catalog; }
        public void setCatalog(PropertyCatalog value) { catalog = value; }

        public String currency() { return currency; }
        public String getCurrency() { return currency; }
        public void setCurrency(String value) { currency = value; }

        public long roomCount() { return roomCount; }
        public long getRoomCount() { return roomCount; }
        public void setRoomCount(long value) { roomCount = value; }

        public long reservationCount() { return reservationCount; }
        public long getReservationCount() { return reservationCount; }
        public void setReservationCount(long value) { reservationCount = value; }

        public long folioItemCount() { return folioItemCount; }
        public long getFolioItemCount() { return folioItemCount; }
        public void setFolioItemCount(long value) { folioItemCount = value; }

        public Instant serverTime() { return serverTime; }
        public Instant getServerTime() { return serverTime; }
        public void setServerTime(Instant value) { serverTime = value; }
    }

    // ============================================================
    // ROOM DIFFERENCE
    // ============================================================

    public static class RoomDiffEntry {

        private String roomNumber;
        private String tier;
        private List<String> changes = new ArrayList<>();
        private BigDecimal rateBeforeInr;
        private BigDecimal rateNowInr;

        public RoomDiffEntry() {
        }

        public RoomDiffEntry(
                String roomNumber,
                String tier,
                List<String> changes,
                BigDecimal rateBeforeInr,
                BigDecimal rateNowInr) {

            this.roomNumber = roomNumber;
            this.tier = tier;
            setChanges(changes);
            this.rateBeforeInr = rateBeforeInr;
            this.rateNowInr = rateNowInr;
        }

        public String roomNumber() { return roomNumber; }
        public String getRoomNumber() { return roomNumber; }
        public void setRoomNumber(String value) { roomNumber = value; }

        public String tier() { return tier; }
        public String getTier() { return tier; }
        public void setTier(String value) { tier = value; }

        public List<String> changes() { return changes; }
        public List<String> getChanges() { return changes; }
        public void setChanges(List<String> value) {
            changes = mutableList(value);
        }

        public BigDecimal rateBeforeInr() { return rateBeforeInr; }
        public BigDecimal getRateBeforeInr() { return rateBeforeInr; }
        public void setRateBeforeInr(BigDecimal value) { rateBeforeInr = value; }

        public BigDecimal rateNowInr() { return rateNowInr; }
        public BigDecimal getRateNowInr() { return rateNowInr; }
        public void setRateNowInr(BigDecimal value) { rateNowInr = value; }
    }

    // ============================================================
    // RESERVATION DIFFERENCE
    // ============================================================

    public static class ReservationDiffEntry {

        private String confirmationCode;
        private String guestName;
        private String changeType;
        private String summary;

        public ReservationDiffEntry() {
        }

        public ReservationDiffEntry(
                String confirmationCode,
                String guestName,
                String changeType,
                String summary) {

            this.confirmationCode = confirmationCode;
            this.guestName = guestName;
            this.changeType = changeType;
            this.summary = summary;
        }

        public String confirmationCode() { return confirmationCode; }
        public String getConfirmationCode() { return confirmationCode; }
        public void setConfirmationCode(String value) { confirmationCode = value; }

        public String guestName() { return guestName; }
        public String getGuestName() { return guestName; }
        public void setGuestName(String value) { guestName = value; }

        public String changeType() { return changeType; }
        public String getChangeType() { return changeType; }
        public void setChangeType(String value) { changeType = value; }

        public String summary() { return summary; }
        public String getSummary() { return summary; }
        public void setSummary(String value) { summary = value; }
    }

    // ============================================================
    // FOLIO DIFFERENCE
    // ============================================================

    public static class FolioDiffEntry {

        private String action;
        private String guest;
        private String category;
        private String description;
        private BigDecimal amountInr;

        public FolioDiffEntry() {
        }

        public FolioDiffEntry(
                String action,
                String guest,
                String category,
                String description,
                BigDecimal amountInr) {

            this.action = action;
            this.guest = guest;
            this.category = category;
            this.description = description;
            this.amountInr = amountInr;
        }

        public String action() { return action; }
        public String getAction() { return action; }
        public void setAction(String value) { action = value; }

        public String guest() { return guest; }
        public String getGuest() { return guest; }
        public void setGuest(String value) { guest = value; }

        public String category() { return category; }
        public String getCategory() { return category; }
        public void setCategory(String value) { category = value; }

        public String description() { return description; }
        public String getDescription() { return description; }
        public void setDescription(String value) { description = value; }

        public BigDecimal amountInr() { return amountInr; }
        public BigDecimal getAmountInr() { return amountInr; }
        public void setAmountInr(BigDecimal value) { amountInr = value; }
    }

    // ============================================================
    // SHIFT DIFFERENCE REPORT
    // ============================================================

    public static class ShiftDiffReport {

        private String baselineLabel;
        private Instant baselineCapturedAt;
        private int deltaOccupiedRooms;
        private BigDecimal deltaGrossBilledInr;
        private BigDecimal deltaCollectedInr;
        private BigDecimal deltaOpenBalanceInr;
        private List<RoomDiffEntry> roomDiffs = new ArrayList<>();
        private List<ReservationDiffEntry> reservationDiffs = new ArrayList<>();
        private List<FolioDiffEntry> folioDiffs = new ArrayList<>();
        private List<String> settingsChanges = new ArrayList<>();

        public ShiftDiffReport() {
        }

        public ShiftDiffReport(
                String baselineLabel,
                Instant baselineCapturedAt,
                int deltaOccupiedRooms,
                BigDecimal deltaGrossBilledInr,
                BigDecimal deltaCollectedInr,
                BigDecimal deltaOpenBalanceInr,
                List<RoomDiffEntry> roomDiffs,
                List<ReservationDiffEntry> reservationDiffs,
                List<FolioDiffEntry> folioDiffs,
                List<String> settingsChanges) {

            this.baselineLabel = baselineLabel;
            this.baselineCapturedAt = baselineCapturedAt;
            this.deltaOccupiedRooms = deltaOccupiedRooms;
            this.deltaGrossBilledInr = deltaGrossBilledInr;
            this.deltaCollectedInr = deltaCollectedInr;
            this.deltaOpenBalanceInr = deltaOpenBalanceInr;
            setRoomDiffs(roomDiffs);
            setReservationDiffs(reservationDiffs);
            setFolioDiffs(folioDiffs);
            setSettingsChanges(settingsChanges);
        }

        public String baselineLabel() { return baselineLabel; }
        public String getBaselineLabel() { return baselineLabel; }
        public void setBaselineLabel(String value) { baselineLabel = value; }

        public Instant baselineCapturedAt() { return baselineCapturedAt; }
        public Instant getBaselineCapturedAt() { return baselineCapturedAt; }
        public void setBaselineCapturedAt(Instant value) {
            baselineCapturedAt = value;
        }

        public int deltaOccupiedRooms() { return deltaOccupiedRooms; }
        public int getDeltaOccupiedRooms() { return deltaOccupiedRooms; }
        public void setDeltaOccupiedRooms(int value) {
            deltaOccupiedRooms = value;
        }

        public BigDecimal deltaGrossBilledInr() { return deltaGrossBilledInr; }
        public BigDecimal getDeltaGrossBilledInr() { return deltaGrossBilledInr; }
        public void setDeltaGrossBilledInr(BigDecimal value) {
            deltaGrossBilledInr = value;
        }

        public BigDecimal deltaCollectedInr() { return deltaCollectedInr; }
        public BigDecimal getDeltaCollectedInr() { return deltaCollectedInr; }
        public void setDeltaCollectedInr(BigDecimal value) {
            deltaCollectedInr = value;
        }

        public BigDecimal deltaOpenBalanceInr() { return deltaOpenBalanceInr; }
        public BigDecimal getDeltaOpenBalanceInr() { return deltaOpenBalanceInr; }
        public void setDeltaOpenBalanceInr(BigDecimal value) {
            deltaOpenBalanceInr = value;
        }

        public List<RoomDiffEntry> roomDiffs() { return roomDiffs; }
        public List<RoomDiffEntry> getRoomDiffs() { return roomDiffs; }
        public void setRoomDiffs(List<RoomDiffEntry> value) {
            roomDiffs = mutableList(value);
        }

        public List<ReservationDiffEntry> reservationDiffs() {
            return reservationDiffs;
        }
        public List<ReservationDiffEntry> getReservationDiffs() {
            return reservationDiffs;
        }
        public void setReservationDiffs(List<ReservationDiffEntry> value) {
            reservationDiffs = mutableList(value);
        }

        public List<FolioDiffEntry> folioDiffs() { return folioDiffs; }
        public List<FolioDiffEntry> getFolioDiffs() { return folioDiffs; }
        public void setFolioDiffs(List<FolioDiffEntry> value) {
            folioDiffs = mutableList(value);
        }

        public List<String> settingsChanges() { return settingsChanges; }
        public List<String> getSettingsChanges() { return settingsChanges; }
        public void setSettingsChanges(List<String> value) {
            settingsChanges = mutableList(value);
        }
    }

    // ============================================================
    // CUSTOMER BILL
    // ============================================================

    public static class CustomerBillDto {

        private String invoiceNumber;
        private String billDate;
        private String propertyName;
        private String propertyGstin;
        private String propertyAddress;
        private Reservation reservation;
        private List<FolioItem> charges = new ArrayList<>();
        private List<FolioItem> payments = new ArrayList<>();
        private BigDecimal taxableSubtotalInr;
        private BigDecimal cgstInr;
        private BigDecimal sgstInr;
        private BigDecimal totalGstInr;
        private BigDecimal grossTotalInr;
        private BigDecimal paidTotalInr;
        private BigDecimal balancePayableInr;
        private boolean settled;
        private String amountInWords;

        public CustomerBillDto() {
        }

        public CustomerBillDto(
                String invoiceNumber,
                String billDate,
                String propertyName,
                String propertyGstin,
                String propertyAddress,
                Reservation reservation,
                List<FolioItem> charges,
                List<FolioItem> payments,
                BigDecimal taxableSubtotalInr,
                BigDecimal cgstInr,
                BigDecimal sgstInr,
                BigDecimal totalGstInr,
                BigDecimal grossTotalInr,
                BigDecimal paidTotalInr,
                BigDecimal balancePayableInr,
                boolean settled,
                String amountInWords) {

            this.invoiceNumber = invoiceNumber;
            this.billDate = billDate;
            this.propertyName = propertyName;
            this.propertyGstin = propertyGstin;
            this.propertyAddress = propertyAddress;
            this.reservation = reservation;
            setCharges(charges);
            setPayments(payments);
            this.taxableSubtotalInr = taxableSubtotalInr;
            this.cgstInr = cgstInr;
            this.sgstInr = sgstInr;
            this.totalGstInr = totalGstInr;
            this.grossTotalInr = grossTotalInr;
            this.paidTotalInr = paidTotalInr;
            this.balancePayableInr = balancePayableInr;
            this.settled = settled;
            this.amountInWords = amountInWords;
        }

        public String invoiceNumber() { return invoiceNumber; }
        public String getInvoiceNumber() { return invoiceNumber; }
        public void setInvoiceNumber(String value) { invoiceNumber = value; }

        public String billDate() { return billDate; }
        public String getBillDate() { return billDate; }
        public void setBillDate(String value) { billDate = value; }

        public String propertyName() { return propertyName; }
        public String getPropertyName() { return propertyName; }
        public void setPropertyName(String value) { propertyName = value; }

        public String propertyGstin() { return propertyGstin; }
        public String getPropertyGstin() { return propertyGstin; }
        public void setPropertyGstin(String value) { propertyGstin = value; }

        public String propertyAddress() { return propertyAddress; }
        public String getPropertyAddress() { return propertyAddress; }
        public void setPropertyAddress(String value) { propertyAddress = value; }

        public Reservation reservation() { return reservation; }
        public Reservation getReservation() { return reservation; }
        public void setReservation(Reservation value) { reservation = value; }

        public List<FolioItem> charges() { return charges; }
        public List<FolioItem> getCharges() { return charges; }
        public void setCharges(List<FolioItem> value) {
            charges = mutableList(value);
        }

        public List<FolioItem> payments() { return payments; }
        public List<FolioItem> getPayments() { return payments; }
        public void setPayments(List<FolioItem> value) {
            payments = mutableList(value);
        }

        public BigDecimal taxableSubtotalInr() { return taxableSubtotalInr; }
        public BigDecimal getTaxableSubtotalInr() { return taxableSubtotalInr; }
        public void setTaxableSubtotalInr(BigDecimal value) {
            taxableSubtotalInr = value;
        }

        public BigDecimal cgstInr() { return cgstInr; }
        public BigDecimal getCgstInr() { return cgstInr; }
        public void setCgstInr(BigDecimal value) { cgstInr = value; }

        public BigDecimal sgstInr() { return sgstInr; }
        public BigDecimal getSgstInr() { return sgstInr; }
        public void setSgstInr(BigDecimal value) { sgstInr = value; }

        public BigDecimal totalGstInr() { return totalGstInr; }
        public BigDecimal getTotalGstInr() { return totalGstInr; }
        public void setTotalGstInr(BigDecimal value) { totalGstInr = value; }

        public BigDecimal grossTotalInr() { return grossTotalInr; }
        public BigDecimal getGrossTotalInr() { return grossTotalInr; }
        public void setGrossTotalInr(BigDecimal value) { grossTotalInr = value; }

        public BigDecimal paidTotalInr() { return paidTotalInr; }
        public BigDecimal getPaidTotalInr() { return paidTotalInr; }
        public void setPaidTotalInr(BigDecimal value) { paidTotalInr = value; }

        public BigDecimal balancePayableInr() { return balancePayableInr; }
        public BigDecimal getBalancePayableInr() { return balancePayableInr; }
        public void setBalancePayableInr(BigDecimal value) {
            balancePayableInr = value;
        }

        public boolean settled() { return settled; }
        public boolean getSettled() { return settled; }
        public void setSettled(boolean value) { settled = value; }

        public String amountInWords() { return amountInWords; }
        public String getAmountInWords() { return amountInWords; }
        public void setAmountInWords(String value) { amountInWords = value; }
    }

    // ============================================================
    // GST CALCULATIONS
    // ============================================================

    public static BigDecimal calculateRoomGstRate(
            BigDecimal nightlyRateInr,
            GstConfig config,
            Integer overridePct) {

        Objects.requireNonNull(
                nightlyRateInr,
                "Nightly rate is required"
        );

        if (nightlyRateInr.signum() < 0) {
            throw new IllegalArgumentException(
                    "Nightly rate cannot be negative"
            );
        }

        if (overridePct != null) {
            if (overridePct < 0 || overridePct > 100) {
                throw new IllegalArgumentException(
                        "GST override must be between 0 and 100"
                );
            }

            return BigDecimal.valueOf(overridePct)
                    .divide(
                            BigDecimal.valueOf(100),
                            4,
                            RoundingMode.HALF_UP
                    );
        }

        Objects.requireNonNull(
                config,
                "GST configuration must be set before checking in a guest"
        );

        Objects.requireNonNull(
                config.lowSlabMaxInr(),
                "Low GST slab threshold is required"
        );

        Objects.requireNonNull(
                config.midSlabMaxInr(),
                "Mid GST slab threshold is required"
        );

        if (nightlyRateInr.compareTo(config.lowSlabMaxInr()) <= 0) {
            return BigDecimal.ZERO;
        }

        if (nightlyRateInr.compareTo(config.midSlabMaxInr()) <= 0) {
            return BigDecimal.valueOf(config.midSlabRatePct())
                    .divide(
                            BigDecimal.valueOf(100),
                            4,
                            RoundingMode.HALF_UP
                    );
        }

        return BigDecimal.valueOf(config.highSlabRatePct())
                .divide(
                        BigDecimal.valueOf(100),
                        4,
                        RoundingMode.HALF_UP
                );
    }

    public static BigDecimal computeGstAmount(
            BigDecimal baseAmount,
            BigDecimal gstRate) {

        Objects.requireNonNull(baseAmount, "Base amount is required");
        Objects.requireNonNull(gstRate, "GST rate is required");

        return baseAmount.multiply(gstRate)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // ============================================================
    // INDIAN CURRENCY WORD CONVERSION
    // ============================================================

    private static final String[] ONES = {
            "",
            "One",
            "Two",
            "Three",
            "Four",
            "Five",
            "Six",
            "Seven",
            "Eight",
            "Nine",
            "Ten",
            "Eleven",
            "Twelve",
            "Thirteen",
            "Fourteen",
            "Fifteen",
            "Sixteen",
            "Seventeen",
            "Eighteen",
            "Nineteen"
    };

    private static final String[] TENS = {
            "",
            "",
            "Twenty",
            "Thirty",
            "Forty",
            "Fifty",
            "Sixty",
            "Seventy",
            "Eighty",
            "Ninety"
    };

    private static String twoDigits(int number) {

        if (number < 0 || number > 99) {
            throw new IllegalArgumentException(
                    "Number must be between 0 and 99"
            );
        }

        if (number < 20) {
            return ONES[number];
        }

        return TENS[number / 10]
                + (number % 10 == 0
                ? ""
                : " " + ONES[number % 10]);
    }

    private static String threeDigits(int number) {

        if (number < 0 || number > 999) {
            throw new IllegalArgumentException(
                    "Number must be between 0 and 999"
            );
        }

        StringBuilder result = new StringBuilder();

        int hundreds = number / 100;
        int remainder = number % 100;

        if (hundreds > 0) {
            result.append(ONES[hundreds]).append(" Hundred");
        }

        if (remainder > 0) {
            if (result.length() > 0) {
                result.append(" ");
            }

            result.append(twoDigits(remainder));
        }

        return result.toString();
    }

    public static String amountInIndianWords(BigDecimal amount) {

        Objects.requireNonNull(amount, "Amount is required");

        BigDecimal normalized = amount.abs()
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal rupeeDecimal =
                normalized.setScale(0, RoundingMode.DOWN);

        if (rupeeDecimal.compareTo(
                BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {

            throw new IllegalArgumentException(
                    "Amount is too large to convert into words"
            );
        }

        long rupees = rupeeDecimal.longValueExact();

        int paise = normalized
                .subtract(rupeeDecimal)
                .movePointRight(2)
                .intValueExact();

        if (rupees == 0 && paise == 0) {
            return "Indian Rupees Zero Only";
        }

        StringBuilder words = new StringBuilder();

        long crore = rupees / 10_000_000L;
        long lakh = (rupees % 10_000_000L) / 100_000L;
        long thousand = (rupees % 100_000L) / 1_000L;
        int remainder = (int) (rupees % 1_000L);

        if (crore > 0) {
            // Handle crore values greater than 99 safely.
            words.append(numberToWords(crore))
                    .append(" Crore ");
        }

        if (lakh > 0) {
            words.append(twoDigits((int) lakh))
                    .append(" Lakh ");
        }

        if (thousand > 0) {
            words.append(twoDigits((int) thousand))
                    .append(" Thousand ");
        }

        if (remainder > 0) {
            words.append(threeDigits(remainder))
                    .append(" ");
        }

        String rupeePart = words.length() > 0
                ? "Indian Rupees " + words.toString().trim()
                : "Indian Rupees Zero";

        String paisePart = paise > 0
                ? " and " + twoDigits(paise) + " Paise"
                : "";

        return rupeePart + paisePart + " Only";
    }

    // ============================================================
    // LARGE NUMBER CONVERSION
    // ============================================================

    private static String numberToWords(long number) {

        if (number < 0) {
            throw new IllegalArgumentException(
                    "Number cannot be negative"
            );
        }

        if (number == 0) {
            return "Zero";
        }

        if (number < 100) {
            return twoDigits((int) number);
        }

        if (number < 1000) {
            return threeDigits((int) number);
        }

        if (number < 100_000L) {

            long thousands = number / 1000;
            int remainder = (int) (number % 1000);

            return numberToWords(thousands)
                    + " Thousand"
                    + (remainder > 0
                    ? " " + threeDigits(remainder)
                    : "");
        }

        if (number < 10_000_000L) {

            long lakhs = number / 100_000L;
            long remainder = number % 100_000L;

            return numberToWords(lakhs)
                    + " Lakh"
                    + (remainder > 0
                    ? " " + numberToWords(remainder)
                    : "");
        }

        long crores = number / 10_000_000L;
        long remainder = number % 10_000_000L;

        return numberToWords(crores)
                + " Crore"
                + (remainder > 0
                ? " " + numberToWords(remainder)
                : "");
    }
}