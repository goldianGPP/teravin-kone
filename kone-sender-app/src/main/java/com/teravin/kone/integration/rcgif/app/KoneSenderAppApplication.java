package com.teravin.kone.integration.rcgif.app;

import com.teravin.kone.integration.rcgif.app.service.SocketManagerService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class KoneSenderAppApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext configurableApplicationContext = SpringApplication.run(KoneSenderAppApplication.class, args);
		SocketManagerService socketManagerService = configurableApplicationContext.getBean(SocketManagerService.class);
		socketManagerService.sendHeartbeatMessage();
	}

}
