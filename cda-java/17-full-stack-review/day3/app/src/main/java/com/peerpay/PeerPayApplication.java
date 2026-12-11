package com.peerpay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PeerPayApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeerPayApplication.class, args);
    }
}
