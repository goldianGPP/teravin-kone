package com.teravin.kone.integration.rcgif.app.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("teravin.kone.timeout")
public class TimeoutProperties {
    private int hostTimeout;
    private int requestTimeout;
}
