package com.aurelia.hotel.service;

import com.aurelia.hotel.dto.CheckoutRequest;
import com.aurelia.hotel.dto.CheckoutResponse;
import com.aurelia.hotel.model.HotelModels.CustomerBillDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final HotelOperationsService hotelOperationsService;

    @Transactional
    public CheckoutResponse checkout(
            String reservationId,
            CheckoutRequest request) {

        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation ID is required");
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Checkout request is required");
        }

        // Generate bill directly from PostgreSQL-backed records.
        CustomerBillDto bill =
                hotelOperationsService.generateCustomerBill(
                        reservationId);

        BigDecimal balance = bill.balancePayableInr();

        if (!bill.settled()) {

            throw new IllegalStateException(
                    "Cannot checkout guest. Outstanding balance ₹"
                            + balance);
        }

        // Complete checkout through the persistence layer.
        return hotelOperationsService.completeCheckout(
                reservationId,
                request);
    }
}