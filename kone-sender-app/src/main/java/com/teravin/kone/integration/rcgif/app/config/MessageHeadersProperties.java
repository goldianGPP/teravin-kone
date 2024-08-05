package com.teravin.kone.integration.rcgif.app.config;


import com.teravin.kone.integration.rcgif.app.domain.RequestHeaders;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@Data
@ConfigurationProperties("kone")
public class MessageHeadersProperties {
    private String endian;
    private Map<String, RequestHeaders>  headers;
}
