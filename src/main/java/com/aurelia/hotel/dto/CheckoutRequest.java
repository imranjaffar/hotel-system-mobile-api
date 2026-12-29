package com.aurelia.hotel.dto;

import lombok.Data;

@Data
public class CheckoutRequest {

    private String paymentMethod;

    private boolean releaseRoom = true;

    private boolean disableDigitalKey = true;

    private boolean markRoomDirty = true;

    private boolean createHousekeepingTask = true;
}