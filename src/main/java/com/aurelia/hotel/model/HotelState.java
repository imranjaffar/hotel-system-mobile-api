package com.aurelia.hotel.model;

import com.aurelia.hotel.model.HotelModels.AuditBaseline;
import com.aurelia.hotel.model.HotelModels.AuditLogEntry;
import com.aurelia.hotel.model.HotelModels.FolioItem;
import com.aurelia.hotel.model.HotelModels.GuestProfile;
import com.aurelia.hotel.model.HotelModels.GstConfig;
import com.aurelia.hotel.model.HotelModels.MaintenanceAsset;
import com.aurelia.hotel.model.HotelModels.MaintenanceTicket;
import com.aurelia.hotel.model.HotelModels.NightAuditRecord;
import com.aurelia.hotel.model.HotelModels.PropertyCatalog;
import com.aurelia.hotel.model.HotelModels.Reservation;
import com.aurelia.hotel.model.HotelModels.RoleDefinition;
import com.aurelia.hotel.model.HotelModels.Room;

import java.util.List;

public record HotelState(
    String propertyName,
    String propertyGstin,
    String propertyAddress,
    GstConfig gstConfig,
    PropertyCatalog catalog,
    List<Room> rooms,
    List<Reservation> reservations,
    List<FolioItem> folioItems,
    AuditBaseline auditBaseline,
    List<MaintenanceAsset> maintenanceAssets,
    List<MaintenanceTicket> maintenanceTickets,
    List<GuestProfile> guestProfiles,
    List<AuditLogEntry> auditLog,
    List<NightAuditRecord> nightAudits,
    List<RoleDefinition> roleDefinitions
) {}
