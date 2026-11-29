package dk.via.pro3.station2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// scheduling is for the job that sends closed trays to rabbitmq
@SpringBootApplication
@EnableScheduling
public class Station2Application {

    public static void main(String[] args) {
        SpringApplication.run(Station2Application.class, args);
    }

}
