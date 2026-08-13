package com.voipplatform.pbxapi;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PbxApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(PbxApiApplication.class, args);
	}

}
