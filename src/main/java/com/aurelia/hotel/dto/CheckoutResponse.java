package com.aurelia.hotel.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CheckoutResponse {

    private boolean success;

    private String reservationId;

    private String roomNumber;

    private String guestName;

    private String checkedOutAt;

    private String message;
}