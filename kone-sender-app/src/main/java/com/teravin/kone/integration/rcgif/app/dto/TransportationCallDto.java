package com.teravin.kone.integration.rcgif.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class TransportationCallDto extends SubHeaderDto{

    private short terminalId;

    private short destinationCallType;

    private byte responseCode;

    private String passengerId;

    private byte servingElevatorId;

    private byte servingDeck;

    private byte sourceFloor;

    private byte sourceSide;

    private byte departureLobby;

    private byte destinationFloor;

    private byte destinationSide;

    private short estimateTimeArrival;

    private byte transferFloor;

    private byte transferSide;

    private byte transferLobby;
}
