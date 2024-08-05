package com.teravin.kone.integration.rcgif.app;

import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import lombok.Getter;


@Getter
public enum MessageType {

    DESTINATION_CALL("destination-call"),
    DISCONNECT_CALL("disconnect-call"),
    HEART_BEAT("heart-beat"),
    TRANSPORTATION_CAL("destination-call");

    private final String value;

    MessageType(String value) {
        this.value = value;
    }

}
