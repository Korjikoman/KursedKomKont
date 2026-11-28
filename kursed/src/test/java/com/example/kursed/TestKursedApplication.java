package com.example.kursed;

import org.springframework.boot.SpringApplication;

public class TestKursedApplication {

	public static void main(String[] args) {
		SpringApplication.from(KursedApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
