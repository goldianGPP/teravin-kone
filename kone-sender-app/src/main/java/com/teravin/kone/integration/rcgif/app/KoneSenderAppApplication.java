package com.teravin.kone.integration.rcgif.app;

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
		SpringApplication.run(KoneSenderAppApplication.class, args);
	}

}
