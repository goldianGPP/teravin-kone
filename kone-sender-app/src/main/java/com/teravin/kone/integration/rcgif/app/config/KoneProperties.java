package com.teravin.kone.integration.rcgif.app.config;

import com.teravin.kone.integration.rcgif.app.domain.TcpHost;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@Data
@ConfigurationProperties("teravin.kone")
public class KoneProperties {

    private String endian;
    private int timeout;
    private int heartbeat;
    private int startReconnect;
    private int endReconnect;
    private List<TcpHost> host;
}
