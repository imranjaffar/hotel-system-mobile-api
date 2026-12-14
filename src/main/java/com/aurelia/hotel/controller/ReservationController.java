package com.aurelia.hotel.controller;

import com.aurelia.hotel.dto.CheckoutRequest;
import com.aurelia.hotel.dto.CheckoutResponse;
import com.aurelia.hotel.model.HotelModels.Reservation;
import com.aurelia.hotel.service.CheckoutService;
import com.aurelia.hotel.service.HotelOperationsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ReservationController {

    private final CheckoutService checkoutService;
    private final HotelOperationsService hotelOperationsService;

    @PostMapping("/{reservationId}/extend-stay")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'inHouse.manage')")
    public Reservation extendStay(
            @PathVariable String reservationId,
            @RequestBody Map<String, Object> request) {
        Object rawNights = request.get("additionalNights");
        if (!(rawNights instanceof Number nights)
                || nights.doubleValue() != nights.intValue()
                || nights.intValue() <= 0) {
            throw new IllegalArgumentException("additionalNights must be a positive whole number");
        }
        return hotelOperationsService.extendStay(reservationId, nights.intValue());
    }

    @PostMapping("/{reservationId}/move-room")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'inHouse.manage')")
    public Reservation moveRoom(
            @PathVariable String reservationId,
            @RequestBody Map<String, Object> request) {
        Object roomNumber = request.get("roomNumber");
        if (!(roomNumber instanceof String number) || number.isBlank()) {
            throw new IllegalArgumentException("roomNumber is required");
        }
        return hotelOperationsService.moveReservation(reservationId, number);
    }

    @PostMapping("/{reservationId}/checkout")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'checkout.manage')")
    public CheckoutResponse checkout(
            @PathVariable String reservationId,
            @RequestBody CheckoutRequest request) {

        return checkoutService.checkout(
                reservationId,
                request);
    }
}