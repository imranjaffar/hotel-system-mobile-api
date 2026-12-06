package com.aurelia.hotel.model;

import com.aurelia.hotel.model.HotelModels.AuditBaseline;
import com.aurelia.hotel.model.HotelModels.FolioItem;
import com.aurelia.hotel.model.HotelModels.GstConfig;
import com.aurelia.hotel.model.HotelModels.PropertyCatalog;
import com.aurelia.hotel.model.HotelModels.Reservation;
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
    AuditBaseline auditBaseline
) {}
