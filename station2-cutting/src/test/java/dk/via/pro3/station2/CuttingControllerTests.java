package dk.via.pro3.station2;

import dk.via.pro3.station2.controller.PartController;
import dk.via.pro3.station2.controller.TrayController;
import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;
import dk.via.pro3.station2.service.CuttingService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// tests the controllers without a database, the service is a mock
class CuttingControllerTests {
    private final CuttingService service = mock(CuttingService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new TrayController(service), new PartController(service))
            .build();

    @Test
    void createTrayGives201WithLocation() throws Exception {
        when(service.createTray(any())).thenReturn(new TrayDTO(4, "LEG", new BigDecimal("20"), BigDecimal.ZERO, false));

        mvc.perform(post("/api/v1/trays").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partType\":\"leg\",\"maxCapacityKg\":20}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/trays/4"))
                .andExpect(jsonPath("$.trayId").value(4))
                .andExpect(jsonPath("$.partType").value("LEG"));
    }

    @Test
    void registerPartGives201() throws Exception {
        when(service.registerPart(any())).thenReturn(new PartDTO(9, "DK-1", "LEG", new BigDecimal("4.5"), 4));

        mvc.perform(post("/api/v1/parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"animalRegistrationNumber\":\"DK-1\",\"partType\":\"LEG\",\"weightKg\":4.5,\"trayId\":4}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/parts/9"))
                .andExpect(jsonPath("$.weightKg").value(4.5));
    }

    @Test
    void serviceErrorsBecomeTheRightStatus() throws Exception {
        when(service.registerPart(any())).thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Tray is full"));
        when(service.closeTray(5)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Tray 5 not found"));

        mvc.perform(post("/api/v1/parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"animalRegistrationNumber\":\"DK-1\",\"partType\":\"LEG\",\"weightKg\":50,\"trayId\":4}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/trays/5/close"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingThingsGive404() throws Exception {
        when(service.getTray(1)).thenReturn(null);
        when(service.getPart(1)).thenReturn(null);
        when(service.getPartsInTray(1)).thenReturn(null);

        mvc.perform(get("/api/v1/trays/1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/parts/1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/trays/1/parts")).andExpect(status().isNotFound());
    }

    @Test
    void partsByAnimalReturnsList() throws Exception {
        when(service.getPartsByAnimal("DK-1")).thenReturn(List.of(
                new PartDTO(1, "DK-1", "LEG", BigDecimal.ONE, 4),
                new PartDTO(2, "DK-1", "HEAD", BigDecimal.TWO, 5)));

        mvc.perform(get("/api/v1/parts/animal/DK-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].partType").value("HEAD"));
    }

    @Test
    void brokenJsonGives400() throws Exception {
        mvc.perform(post("/api/v1/trays").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
