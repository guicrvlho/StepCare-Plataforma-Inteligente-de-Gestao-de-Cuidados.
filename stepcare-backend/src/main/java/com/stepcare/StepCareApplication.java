package com.stepcare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** @EnableScheduling liga os jobs periódicos (alerta de plantão não iniciado, check-in, resumo do dia). */
@SpringBootApplication
@EnableScheduling
public class StepCareApplication {

    public static void main(String[] args) {
        SpringApplication.run(StepCareApplication.class, args);
    }
}
