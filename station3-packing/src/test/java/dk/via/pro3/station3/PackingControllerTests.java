package dk.via.pro3.station3;

import dk.via.pro3.station3.controller.PartController;
import dk.via.pro3.station3.controller.ProductController;
import dk.via.pro3.station3.controller.TrayController;
import dk.via.pro3.station3.dto.PartDTO;
import dk.via.pro3.station3.dto.ProductDTO;
import dk.via.pro3.station3.dto.TrayDTO;
import dk.via.pro3.station3.service.PackingService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PackingControllerTests {
    private static final String TRAY_JSON =
            "{\"trayId\":5,\"partType\":\"LEG\",\"maxCapacityKg\":20,\"parts\":[{\"partId\":11,\"animalRegistrationNumber\":\"DK-1\",\"weightKg\":9.5}]}";
    private static final String PRODUCT_JSON = "{\"productType\":\"SAME_TYPE\",\"partIds\":[11]}";

    private final PackingService service = mock(PackingService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new TrayController(service), new PartController(service), new ProductController(service))
            .build();

    private final TrayDTO tray = new TrayDTO(5, "LEG", LocalDateTime.of(2026, 11, 29, 10, 0), 1, 1);
    private final PartDTO part = new PartDTO(11, 5, "DK-1", "LEG", new BigDecimal("9.5"), null);
    private final ProductDTO product = new ProductDTO(3, "SAME_TYPE", "LEG package", LocalDate.of(2026, 11, 29),
            new BigDecimal("9.5"), List.of(5), List.of("DK-1"), List.of(part));

    @Test
    void newTrayGives201WithLocation() throws Exception {
        when(service.receiveTray(any())).thenReturn(true);
        when(service.getTray(5)).thenReturn(tray);

        mvc.perform(post("/api/v1/trays").contentType(MediaType.APPLICATION_JSON).content(TRAY_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/trays/5"))
                .andExpect(jsonPath("$.partCount").value(1));
    }

    @Test
    void trayReceivedAgainGives200() throws Exception {
        when(service.receiveTray(any())).thenReturn(false);
        when(service.getTray(5)).thenReturn(tray);

        mvc.perform(post("/api/v1/trays").contentType(MediaType.APPLICATION_JSON).content(TRAY_JSON))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void trayLookups() throws Exception {
        when(service.getTray(5)).thenReturn(tray);
        when(service.getAllTrays()).thenReturn(List.of(tray));

        mvc.perform(get("/api/v1/trays/5")).andExpect(status().isOk()).andExpect(jsonPath("$.partType").value("LEG"));
        mvc.perform(get("/api/v1/trays/6")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/trays")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void availablePartsCanBeFilteredByType() throws Exception {
        when(service.getAvailableParts("leg")).thenReturn(List.of(part));
        when(service.getAvailableParts(null)).thenReturn(List.of(part, part));

        mvc.perform(get("/api/v1/parts/available").param("partType", "leg"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].partId").value(11));
        mvc.perform(get("/api/v1/parts/available")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void packProductGives201WithLocation() throws Exception {
        when(service.packProduct(any())).thenReturn(product);

        mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(PRODUCT_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/products/3"))
                .andExpect(jsonPath("$.trayIds[0]").value(5))
                .andExpect(jsonPath("$.animalRegistrationNumbers[0]").value("DK-1"));
    }

    @Test
    void serviceErrorsBecomeTheRightStatus() throws Exception {
        for (HttpStatus status : List.of(HttpStatus.BAD_REQUEST, HttpStatus.NOT_FOUND, HttpStatus.CONFLICT)) {
            doThrow(new ResponseStatusException(status)).when(service).packProduct(any());
            mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(PRODUCT_JSON))
                    .andExpect(status().is(status.value()));
        }
        when(service.receiveTray(any())).thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));
        mvc.perform(post("/api/v1/trays").contentType(MediaType.APPLICATION_JSON).content(TRAY_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void brokenJsonGives400() throws Exception {
        mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void productLookups() throws Exception {
        when(service.getProduct(3)).thenReturn(product);
        when(service.getAllProducts()).thenReturn(List.of(product));
        when(service.getProductsByAnimal("DK-1")).thenReturn(List.of(product));

        mvc.perform(get("/api/v1/products/3")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("LEG package"));
        mvc.perform(get("/api/v1/products/4")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/products")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/products/animal/DK-1")).andExpect(jsonPath("$[0].productId").value(3));
        mvc.perform(get("/api/v1/products/animal/DK-9")).andExpect(jsonPath("$.length()").value(0));
    }
}
