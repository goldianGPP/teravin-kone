package com.teravin.kone.integration.rcgif.app.dto;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class DestinationCallDto extends SubHeaderDto{

    private short terminalId;

    private short destinationCallType;

    private byte callState;

    private String passengerId;

    private byte sourceFloor;

    private byte sourceSide;

    private byte destinationFloor;

    private byte destinationSide;

    private byte numberOfPassenger;

    private String lift;
}
