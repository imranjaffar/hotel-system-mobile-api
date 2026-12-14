package com.aurelia.hotel.service;

import com.aurelia.hotel.dto.CheckoutRequest;
import com.aurelia.hotel.dto.CheckoutResponse;
import com.aurelia.hotel.model.HotelModels.CustomerBillDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final HotelOperationsService hotelOperationsService;

    public CheckoutResponse checkout(
            String reservationId,
            CheckoutRequest request) {

        CustomerBillDto bill =
                hotelOperationsService
                        .generateCustomerBill(
                                reservationId);

        if (!bill.settled()) {

            throw new IllegalStateException(
                    "Outstanding balance ₹"
                            + bill.balancePayableInr());
        }

        return hotelOperationsService
                .completeCheckout(
                        reservationId,
                        request);
    }
}