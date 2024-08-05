package com.teravin.kone.integration.rcgif.app.config;

import com.teravin.kone.integration.rcgif.app.domain.TcpHost;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@Data
@ConfigurationProperties("teravin.kone")
public class HostProperties {
    private Map<String, TcpHost> hosts;
}
