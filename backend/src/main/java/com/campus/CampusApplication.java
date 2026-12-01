package com.campus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CampusApplication {

    private static final Logger log = LoggerFactory.getLogger(CampusApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(CampusApplication.class, args);
        log.info("====================================================================");
        log.info("CAMPUS RESOURCE ALLOCATION & CONFLICT PREVENTION SYSTEM STARTED");
        log.info("Spring Boot REST Backend is active on port: 8080");
        log.info("SLA Escalation daemon active. Audit Trail ready.");
        log.info("====================================================================");
    }
}
