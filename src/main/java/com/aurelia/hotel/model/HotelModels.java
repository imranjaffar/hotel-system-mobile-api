package com.aurelia.hotel.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class HotelModels {

    public record RoomTierDefinition(
        String name,
        BigDecimal defaultRateInr,
        BigDecimal rackRateInr,
        int defaultSqm,
        int defaultMaxGuests,
        String image
    ) {}

    public record FolioCategoryDefinition(
        String name,
        String sacCode,
        String type // "charge" or "credit"
    ) {}

    public record PropertyCatalog(
        List<RoomTierDefinition> roomTiers,
        List<String> wings,
        java.util.Map<String, String> wingPhotos,
        boolean showHotelWing,
        List<String> roomStatuses,
        List<String> housekeepingStates,
        List<String> idTypes,
        List<String> loyaltyTiers,
        List<String> bookingSources,
        List<String> paymentMethods,
        List<FolioCategoryDefinition> folioCategories,
        List<String> attendants,
        List<Integer> gstSlabsPct
    ) {}

    public record GstConfig(
        BigDecimal lowSlabMaxInr,
        BigDecimal midSlabMaxInr,
        int midSlabRatePct,
        int highSlabRatePct,
        int diningGstRatePct,
        int spaGstRatePct
    ) {}

    public record Room(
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
        Instant lastUpdated
    ) {}

    public record Reservation(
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
        String digitalKeyCode
    ) {}

    public record FolioItem(
        String id,
        String reservationId,
        String category,
        String description,
        String sacCode,
        int quantity,
        BigDecimal unitPriceInr,
        BigDecimal amountInr,
        String paymentMethod,
        Instant createdAt
    ) {}

    public record AuditBaseline(
        Instant capturedAt,
        String label,
        String propertyName,
        String propertyGstin,
        GstConfig gstConfig,
        PropertyCatalog catalog,
        List<Room> rooms,
        List<Reservation> reservations,
        List<FolioItem> folioItems
    ) {}

    public record MaintenanceAsset(
        String id,
        String name,
        String category,
        String roomNumber,
        String status,
        String notes,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record MaintenanceTicket(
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
        Instant completedAt
    ) {}

    public record GuestProfile(
        String id,
        String identityKey,
        String guestName,
        String guestPhone,
        String guestEmail,
        String loyaltyTier,
        List<String> preferences,
        String notes,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record GuestCrmRecord(
        GuestProfile profile,
        List<Reservation> visits,
        int totalNights,
        BigDecimal totalSpendInr
    ) {}

    public record AuditLogEntry(
        String id,
        Instant timestamp,
        String actor,
        String category,
        String action,
        String summary,
        String entityId
    ) {}

    public record NightAuditRecord(
        String id,
        LocalDate businessDate,
        Instant runAt,
        String runBy,
        int arrivals,
        int departures,
        int inHouseGuests,
        int dirtyRooms,
        int openMaintenanceTickets,
        BigDecimal outstandingBalanceInr
    ) {}

    public record RoleDefinition(
        String name,
        List<String> permissions
    ) {}

    public record PermissionDefinition(
        String key,
        String label,
        String description
    ) {}

    public record PropertySnapshot(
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
        Instant serverTime
    ) {}

    public record RoomDiffEntry(
        String roomNumber,
        String tier,
        List<String> changes,
        BigDecimal rateBeforeInr,
        BigDecimal rateNowInr
    ) {}

    public record ReservationDiffEntry(
        String confirmationCode,
        String guestName,
        String changeType,
        String summary
    ) {}

    public record FolioDiffEntry(
        String action,
        String guest,
        String category,
        String description,
        BigDecimal amountInr
    ) {}

    public record ShiftDiffReport(
        String baselineLabel,
        Instant baselineCapturedAt,
        int deltaOccupiedRooms,
        BigDecimal deltaGrossBilledInr,
        BigDecimal deltaCollectedInr,
        BigDecimal deltaOpenBalanceInr,
        List<RoomDiffEntry> roomDiffs,
        List<ReservationDiffEntry> reservationDiffs,
        List<FolioDiffEntry> folioDiffs,
        List<String> settingsChanges
    ) {}

    public record CustomerBillDto(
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
        String amountInWords
    ) {}

    /**
     * Indian GST Hotel Accommodation Tariff Slab Calculator (SAC 996311) with optional per-room override.
     */
    public static BigDecimal calculateRoomGstRate(
        BigDecimal nightlyRateInr,
        GstConfig config,
        Integer overridePct
    ) {
        if (overridePct != null && overridePct >= 0) {
            return BigDecimal.valueOf(overridePct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        }
        GstConfig effective = java.util.Objects.requireNonNull(config, "GST configuration must be set before checking in a guest");
        if (nightlyRateInr.compareTo(effective.lowSlabMaxInr()) <= 0) {
            return BigDecimal.ZERO;
        }
        if (nightlyRateInr.compareTo(effective.midSlabMaxInr()) <= 0) {
            return BigDecimal.valueOf(effective.midSlabRatePct()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(effective.highSlabRatePct()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
    }

    public static BigDecimal computeGstAmount(BigDecimal baseAmount, BigDecimal gstRate) {
        return baseAmount.multiply(gstRate).setScale(2, RoundingMode.HALF_UP);
    }

    private static final String[] ONES = {
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    };
    private static final String[] TENS = {
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private static String twoDigits(int n) {
        if (n < 20) return ONES[n];
        return TENS[n / 10] + (n % 10 != 0 ? " " + ONES[n % 10] : "");
    }

    public static String amountInIndianWords(BigDecimal amount) {
        BigDecimal abs = amount.abs();
        long rupees = abs.longValue();
        int paise = abs.subtract(BigDecimal.valueOf(rupees)).multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        if (rupees == 0 && paise == 0) {
            return "Indian Rupees Zero Only";
        }
        StringBuilder sb = new StringBuilder();
        long crore = rupees / 10_000_000L;
        long lakh = (rupees % 10_000_000L) / 100_000L;
        long thousand = (rupees % 100_000L) / 1_000L;
        long hundred = (rupees % 1_000L) / 100L;
        int rem = (int) (rupees % 100L);

        if (crore > 0) sb.append(twoDigits((int) crore)).append(" Crore ");
        if (lakh > 0) sb.append(twoDigits((int) lakh)).append(" Lakh ");
        if (thousand > 0) sb.append(twoDigits((int) thousand)).append(" Thousand ");
        if (hundred > 0) sb.append(ONES[(int) hundred]).append(" Hundred ");
        if (rem > 0) sb.append(twoDigits(rem)).append(" ");

        String rupeePart = sb.length() > 0 ? "Indian Rupees " + sb.toString().trim() : "Indian Rupees Zero";
        String paisePart = paise > 0 ? " and " + twoDigits(paise) + " Paise" : "";
        return rupeePart + paisePart + " Only";
    }
}
