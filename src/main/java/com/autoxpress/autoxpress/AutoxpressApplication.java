package com.autoxpress.autoxpress;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class AutoxpressApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutoxpressApplication.class, args);
	}

	@EventListener(ApplicationReadyEvent.class)
	public void printLocalAddress() {
		System.out.println("AutoXpress is running: http://localhost:8080");
	}

}


