package com.teravin.kone.integration.rcgif.app.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("teravin.kone.disconnect")
public class DisconnectProperties {
    private int minDelay;
    private int maxDelay;
}
