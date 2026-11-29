package dk.via.pro3.station2;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;
import dk.via.pro3.station2.repository.PartRepository;
import dk.via.pro3.station2.repository.TrayRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// only runs when STATION2_TEST_DATABASE_URL points to a database made with database/schema.sql
// (DB_PASSWORD has to be set too). rabbitmq is pointed at a port where nothing runs,
// so this also checks that station 2 keeps working when the network is down
@EnabledIfEnvironmentVariable(named = "STATION2_TEST_DATABASE_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.rabbitmq.port=1", "station2.publish.delay=200"})
class CuttingIntegrationTests {
    @Autowired private TrayRepository trayRepository;
    @Autowired private PartRepository partRepository;
    @Value("${local.server.port}") private int port;

    private final String animal = "TEST-" + UUID.randomUUID();
    private final List<Integer> trayIds = new ArrayList<>();

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("STATION2_TEST_DATABASE_URL"));
    }

    @Test
    void wholeCuttingFlowWorksWithRealDatabaseAndNoRabbit() throws Exception {
        RestClient client = RestClient.create("http://localhost:" + port);

        var created = client.post().uri("/api/v1/trays")
                .body(new TrayDTO(null, "leg", new BigDecimal("10"), null, false))
                .retrieve().toEntity(TrayDTO.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        TrayDTO tray = created.getBody();
        trayIds.add(tray.trayId());
        assertThat(tray.partType()).isEqualTo("LEG");
        URI location = created.getHeaders().getLocation();

        assertThat(postPart(client, "LEG", "4", tray.trayId())).isEqualTo(201);
        assertThat(postPart(client, "leg", "6", tray.trayId())).isEqualTo(201);
        // tray is full now
        assertThat(postPart(client, "LEG", "0.001", tray.trayId())).isEqualTo(409);
        assertThat(postPart(client, "HEAD", "1", tray.trayId())).isEqualTo(400);
        assertThat(postPart(client, "LEG", "1", 999999)).isEqualTo(404);
        assertThat(postPart(client, "LEG", "0", tray.trayId())).isEqualTo(400);

        TrayDTO read = client.get().uri(location).retrieve().body(TrayDTO.class);
        assertThat(read.currentWeightKg()).isEqualByComparingTo("10");
        assertThat(client.get().uri("/api/v1/trays/{id}/parts", tray.trayId()).retrieve().body(PartDTO[].class))
                .hasSize(2);
        assertThat(client.get().uri("/api/v1/parts/animal/{reg}", animal).retrieve().body(PartDTO[].class))
                .hasSize(2).allSatisfy(p -> assertThat(p.trayId()).isEqualTo(tray.trayId()));

        assertThat(status(client.post().uri("/api/v1/trays/{id}/close", tray.trayId()))).isEqualTo(200);
        assertThat(status(client.post().uri("/api/v1/trays/{id}/close", tray.trayId()))).isEqualTo(409);
        assertThat(postPart(client, "LEG", "1", tray.trayId())).isEqualTo(409);

        TrayDTO empty = client.post().uri("/api/v1/trays")
                .body(new TrayDTO(null, "HEAD", new BigDecimal("5"), null, false))
                .retrieve().body(TrayDTO.class);
        trayIds.add(empty.trayId());
        assertThat(status(client.post().uri("/api/v1/trays/{id}/close", empty.trayId()))).isEqualTo(409);

        // the publisher has tried a few times by now, rabbit is down so the tray waits in the db
        Thread.sleep(1000);
        assertThat(trayRepository.findById(tray.trayId()).orElseThrow().isPublished()).isFalse();
        assertThat(trayRepository.findById(tray.trayId()).orElseThrow().isClosed()).isTrue();
    }

    private int postPart(RestClient client, String type, String weight, int trayId) {
        return status(client.post().uri("/api/v1/parts")
                .body(new PartDTO(null, animal, type, new BigDecimal(weight), trayId)));
    }

    private static int status(RestClient.RequestBodySpec request) {
        return request.<Integer>exchange((req, response) -> response.getStatusCode().value());
    }

    @AfterEach
    void cleanUp() {
        partRepository.deleteAll(partRepository.findByAnimalRegistrationNumber(animal));
        trayRepository.deleteAllById(trayIds);
    }
}
