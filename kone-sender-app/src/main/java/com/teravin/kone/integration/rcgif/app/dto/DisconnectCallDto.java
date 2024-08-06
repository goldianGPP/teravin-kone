package com.teravin.kone.integration.rcgif.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@AllArgsConstructor
public class DisconnectCallDto {

    private short reason;
}
