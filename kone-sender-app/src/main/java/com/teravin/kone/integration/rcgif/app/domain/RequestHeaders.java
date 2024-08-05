package com.teravin.kone.integration.rcgif.app.domain;

import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import lombok.Data;

@Data
public class RequestHeaders {
    HeaderDto header;
    SubHeaderDto subHeader;

    @Override
    public String toString() {
        if(subHeader != null)
            return header.toString() + subHeader.toString();
        else
            return header.toString();
    }
}
