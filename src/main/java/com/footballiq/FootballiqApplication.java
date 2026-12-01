package com.footballiq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class FootballiqApplication {

	public static void main(String[] args) {
		SpringApplication.run(FootballiqApplication.class, args);
	}
}