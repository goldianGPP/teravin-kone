package com.teravin.kone.integration.rcgif.app.dto;

import lombok.Data;

@Data
public class TransportationCallResponseDto {
    private TransportationCallDto primaryTransportationCallDto;
    private TransportationCallDto backupTransportationCallDto;
}
