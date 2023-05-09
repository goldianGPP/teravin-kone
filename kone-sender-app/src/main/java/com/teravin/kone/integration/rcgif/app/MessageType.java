package com.teravin.kone.integration.rcgif.app;

import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;


public enum MessageType {

    DESTINATION_CALL(
            new HeaderDto(null, "00000038", "8000", "8000"),
            new SubHeaderDto("0001", "01", "00", null, "00000002", "00000000", null)
    ),
    DISCONNECT_CALL(
            new HeaderDto(null, "0000001f", "8000", "8000"),
            new SubHeaderDto("0066", null, null, "0001", "00000003", "00000000", null)
    ),
    HEART_BEAT(
            new HeaderDto(null, "00000011", "8000", "8002"),
            new SubHeaderDto(null, null, null, null, null, null, null)
    ),
    TRANSPORTATION_CAL(
            new HeaderDto(null, "00000040", "8000", "8000"),
            new SubHeaderDto("0002", "01", "00", null, "00000001", "00000002", null)
    );

    private final HeaderDto headerDto;
    private final SubHeaderDto subHeaderDto;

    MessageType(HeaderDto headerDto, SubHeaderDto subHeaderDto) {
        this.headerDto = headerDto;
        this.subHeaderDto = subHeaderDto;
    }

    public HeaderDto getHeader(){
        return headerDto;
    }

    public SubHeaderDto getSubheader() {
        return subHeaderDto;
    }
}
