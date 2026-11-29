package dk.via.pro3.slaughterhouse.rest;

import dk.via.pro3.slaughterhouse.repository.AnimalRepository;
import dk.via.pro3.slaughterhouse.rest.dto.AnimalDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "SLAUGHTERHOUSE_TEST_DATABASE_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.jpa.show-sql=false")
class AnimalRegistrationIntegrationTests {
    @Autowired private AnimalRepository repository;
    @LocalServerPort private int port;
    @DynamicPropertySource static void testDatabase(DynamicPropertyRegistry registry) { registry.add("spring.datasource.url", () -> System.getenv("SLAUGHTERHOUSE_TEST_DATABASE_URL")); }

    @Test void animalRegistrationAndLookupsWork() {
        RestClient client = RestClient.create("http://localhost:" + port);
        String prefix = "TEST-" + UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 11, 5);
        AnimalDTO animal = new AnimalDTO(prefix, "Pig", new BigDecimal("120.125"), date, prefix + " Farm");
        var response = client.post().uri("/api/v1/animals").body(animal).retrieve().toBodilessEntity();
        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(repository.findById(prefix).orElseThrow().getWeightKg()).isEqualByComparingTo(animal.weightKg());
        assertThat(client.get().uri("/api/v1/animals/{id}", prefix).retrieve().body(AnimalDTO.class)).isEqualTo(animal);
        assertThat(client.get().uri("/api/v1/animals/date/{date}", date).retrieve().body(AnimalDTO[].class)).contains(animal);
        assertThat(client.get().uri("/api/v1/animals/origin/{origin}", animal.origin()).retrieve().body(AnimalDTO[].class)).contains(animal);
        assertThat(client.post().uri("/api/v1/animals").body(animal).<Integer>exchange((req,res)->res.getStatusCode().value())).isEqualTo(409);
        assertThat(client.post().uri("/api/v1/animals").contentType(MediaType.APPLICATION_JSON).body("{\"registrationNumber\":\"invalid\",\"weightKg\":0}").<Integer>exchange((req,res)->res.getStatusCode().value())).isEqualTo(400);
        repository.deleteById(prefix);
    }
}