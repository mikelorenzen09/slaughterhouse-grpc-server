package dk.via.pro3.slaughterhouse.rest;

import dk.via.pro3.slaughterhouse.rest.controller.AnimalController;
import dk.via.pro3.slaughterhouse.rest.dto.AnimalDTO;
import dk.via.pro3.slaughterhouse.rest.service.AnimalService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnimalControllerTests {
    private static final String BODY =
            "{\"registrationNumber\":\"DK-1\",\"species\":\"Pig\",\"weightKg\":120.5,\"arrivalDate\":\"2026-11-05\",\"origin\":\"Farm A\"}";

    private final AnimalService service = mock(AnimalService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AnimalController(service)).build();

    private final AnimalDTO animal = new AnimalDTO("DK-1", "Pig", new BigDecimal("120.5"),
            LocalDate.of(2026, 11, 5), "Farm A");

    @Test
    void registerGives201WithLocation() throws Exception {
        when(service.registerAnimal(any())).thenReturn(animal);

        mvc.perform(post("/api/v1/animals").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/animals/DK-1"));
        verify(service).registerAnimal(animal);
    }

    @Test
    void serviceErrorsBecomeTheRightStatus() throws Exception {
        for (HttpStatus status : List.of(HttpStatus.BAD_REQUEST, HttpStatus.CONFLICT)) {
            doThrow(new ResponseStatusException(status)).when(service).registerAnimal(any());
            mvc.perform(post("/api/v1/animals").contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().is(status.value()));
        }
    }

    @Test
    void brokenJsonGives400() throws Exception {
        mvc.perform(post("/api/v1/animals").contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void getAnimal() throws Exception {
        when(service.getAnimal("DK-1")).thenReturn(animal);

        mvc.perform(get("/api/v1/animals/DK-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("Farm A"))
                .andExpect(jsonPath("$.arrivalDate").value("2026-11-05"));
        mvc.perform(get("/api/v1/animals/DK-404")).andExpect(status().isNotFound());
    }

    @Test
    void findByDate() throws Exception {
        when(service.getAnimalsByDate(LocalDate.of(2026, 11, 5))).thenReturn(List.of(animal));

        mvc.perform(get("/api/v1/animals/date/2026-11-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].registrationNumber").value("DK-1"));
        mvc.perform(get("/api/v1/animals/date/not-a-date")).andExpect(status().isBadRequest());
    }

    @Test
    void findByOrigin() throws Exception {
        when(service.getAnimalsByOrigin("Farm A")).thenReturn(List.of(animal));

        mvc.perform(get("/api/v1/animals/origin/Farm A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/animals/origin/Nowhere"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
