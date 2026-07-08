package com.codefingers.FaceAuth;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FaceAuthApplication {
	public static void main(String[] args) {
		String profile = System.getenv("SPRING_PROFILES_ACTIVE");
		if (profile == null) {
			System.setProperty("spring.profiles.active", "dev");
		}
		SpringApplication.run(FaceAuthApplication.class, args);
	}
}
