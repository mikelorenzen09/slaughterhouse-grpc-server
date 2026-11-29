package dk.via.pro3.traceability;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TraceabilityApplication {
    public static void main(String[] args) { SpringApplication.run(TraceabilityApplication.class, args); }
}