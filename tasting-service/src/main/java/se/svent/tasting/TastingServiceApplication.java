package se.svent.tasting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// EnableScheduling turns on timers like the morning exchange rate update
@SpringBootApplication
@EnableScheduling
public class TastingServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TastingServiceApplication.class, args);
	}

}