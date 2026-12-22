package com.allstocker;

import org.springframework.boot.SpringApplication;

public class TestAllstockerApplication {

	public static void main(String[] args) {
		SpringApplication.from(AllstockerApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
