package com.teravin.kone.integration.rcgif.app.dto;

import lombok.Data;

import javax.validation.constraints.Size;

@Data
public class DestinationCallDto  {

    private short terminalId;

    private short destinationCallType;

    private byte callState;

    @Size(max = 32)
    private String passengerId;

    private byte sourceFloor;

    private byte sourceSide;

    private byte destinationFloor;

    private byte destinationSide;

    private byte numberOfPassenger;

    @Size(max = 8)
    private String lift;
}
