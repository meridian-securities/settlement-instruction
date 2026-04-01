package com.meridian.settlement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;

@SpringBootApplication
@EnableJms
public class SettlementInstructionApplication {

    public static void main(String[] args) {
        SpringApplication.run(SettlementInstructionApplication.class, args);
    }
}
