package com.teravin.kone.integration.rcgif.app.dto;

import com.teravin.base.util.StringUtils;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class SubHeaderDto extends HeaderDto {

    private String applicationMessageType;
    private String majorVersion;
    private String minorVersion;
    private String protocolVersion;
    private String messageId;
    private String responseId;
    private String timeStamp;

    public SubHeaderDto() {}

    public SubHeaderDto(String applicationMessageType, String majorVersion, String minorVersion, String protocolVersion, String messageId, String responseId, String timeStamp) {
        this.applicationMessageType = applicationMessageType;
        this.majorVersion = majorVersion;
        this.minorVersion = minorVersion;
        this.protocolVersion = protocolVersion;
        this.messageId = messageId;
        this.responseId = responseId;
        this.timeStamp = timeStamp;
    }

    @Override
    public String toString() {
        return StringUtils.nullToEmpty(applicationMessageType)+StringUtils.nullToEmpty(majorVersion)+StringUtils.nullToEmpty(minorVersion)+StringUtils.nullToEmpty(protocolVersion)+StringUtils.nullToEmpty(messageId)+StringUtils.nullToEmpty(responseId)+StringUtils.nullToEmpty(timeStamp);
    }
}
