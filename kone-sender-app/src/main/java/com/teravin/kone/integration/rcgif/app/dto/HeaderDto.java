package com.teravin.kone.integration.rcgif.app.dto;

import com.teravin.base.util.StringUtils;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HeaderDto {

    private String endian;
    private String length;
    private String appDestinationCall;
    private String destinationCall;

    public HeaderDto(){}

    public HeaderDto(String endian, String length, String appDestinationCall, String destinationCall) {
        this.endian = endian;
        this.length = length;
        this.appDestinationCall = appDestinationCall;
        this.destinationCall = destinationCall;
    }

    @Override
    public String toString() {
        return StringUtils.nullToEmpty(endian)+StringUtils.nullToEmpty(length)+StringUtils.nullToEmpty(appDestinationCall)+StringUtils.nullToEmpty(destinationCall);
    }
}
