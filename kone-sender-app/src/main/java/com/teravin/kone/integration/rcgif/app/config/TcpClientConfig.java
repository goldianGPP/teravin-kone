package com.teravin.kone.integration.rcgif.app.config;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import com.teravin.kone.integration.rcgif.app.domain.KoneSettings;
import com.teravin.kone.integration.rcgif.app.service.SocketClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Slf4j
@EnableConfigurationProperties(KoneProperties.class)
@Configuration
public class TcpClientConfig {

    @Autowired
    private KoneProperties koneProperties;

    @Bean
    public KoneSettings koneSettings(){
        KoneSettings koneSettings = new KoneSettings();
        koneSettings.setEndian(EndianSize.valueOf(koneProperties.getEndian()));
        koneSettings.setHeartbeat(koneProperties.getHeartbeat());
        koneSettings.setTimeout(koneProperties.getTimeout());
        koneSettings.setStartReconnect(koneProperties.getStartReconnect());
        koneSettings.setEndReconnect(koneProperties.getEndReconnect());

        log.info(koneSettings.toString());
        return koneSettings;
    }

    @Bean
    public ScheduledExecutorService scheduledExecutorService() {
        return Executors.newSingleThreadScheduledExecutor();
    }

    @Bean
    public List<SocketClientService> socketClientServices() {
        List<SocketClientService> socketClientServices = new ArrayList<>();
        koneProperties.getHost().forEach(tcpHostDto -> {
            try {
                SocketClientService socketClientService = new SocketClientService(tcpHostDto, koneProperties.getTimeout());
                socketClientService.connect();
                socketClientServices.add(socketClientService);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        return socketClientServices;
    }
}
