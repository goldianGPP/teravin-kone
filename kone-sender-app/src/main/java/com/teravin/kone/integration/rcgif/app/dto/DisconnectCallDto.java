package com.teravin.kone.integration.rcgif.app.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DisconnectCallDto extends SubHeaderDto{

    private short reason;

    private boolean reconnect;
}
