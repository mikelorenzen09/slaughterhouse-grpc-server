package dk.via.pro3.slaughterhouse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SlaughterhouseApplication {

    public static void main(String[] args) {
        SpringApplication.run(SlaughterhouseApplication.class, args);
    }

}
