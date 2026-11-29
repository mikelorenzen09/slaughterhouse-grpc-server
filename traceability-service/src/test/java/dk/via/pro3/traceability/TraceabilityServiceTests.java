package dk.via.pro3.traceability;

import dk.via.pro3.traceability.messaging.AnimalRegisteredEvent;
import dk.via.pro3.traceability.messaging.ProductPackedEvent;
import dk.via.pro3.traceability.messaging.TrayClosedEvent;
import dk.via.pro3.traceability.model.TraceProduct;
import dk.via.pro3.traceability.repository.TraceAnimalRepository;
import dk.via.pro3.traceability.repository.TracePartRepository;
import dk.via.pro3.traceability.repository.TraceProductRepository;
import dk.via.pro3.traceability.repository.TraceTrayRepository;
import dk.via.pro3.traceability.service.TraceabilityService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TraceabilityServiceTests {
    private final TraceAnimalRepository animals = mock(TraceAnimalRepository.class);
    private final TraceTrayRepository trays = mock(TraceTrayRepository.class);
    private final TraceProductRepository products = mock(TraceProductRepository.class);
    private final TracePartRepository parts = mock(TracePartRepository.class);
    private final TraceabilityService service = new TraceabilityService(animals, trays, products, parts);

    @Test void storesAllThreeEvents() {
        when(animals.existsById("DK-1")).thenReturn(false);
        when(trays.findById(5)).thenReturn(Optional.empty());
        when(products.existsById(8)).thenReturn(false);
        when(parts.findById(12)).thenReturn(Optional.empty());
        service.receiveAnimal(new AnimalRegisteredEvent("DK-1", "Pig", BigDecimal.TEN, LocalDate.parse("2026-11-01"), "Farm"));
        service.receiveTray(new TrayClosedEvent(5, "LEG", BigDecimal.valueOf(20), List.of(new TrayClosedEvent.PartInfo(12, "DK-1", BigDecimal.ONE))));
        service.receiveProduct(new ProductPackedEvent(8, "SAME_TYPE", "Legs", LocalDate.parse("2026-11-02"), List.of(5), List.of(new ProductPackedEvent.PartInfo(12, 5, "DK-1", "LEG", BigDecimal.ONE))));
        verify(animals).save(any()); verify(trays).save(any()); verify(products).save(any()); verify(parts, times(2)).save(any());
    }

    @Test void recallsFromProductToAnimalsAndAnimalToProducts() {
        TraceProduct product = new TraceProduct(); product.setProductId(8); product.setName("Legs"); product.setProductType("SAME_TYPE"); product.setPackagedDate(LocalDate.parse("2026-11-02"));
        when(products.existsById(8)).thenReturn(true);
        when(parts.findAnimalNumbersByProductId(8)).thenReturn(List.of("DK-1", "DK-2"));
        when(parts.findProductsByAnimal("DK-1")).thenReturn(List.of(product));
        assertThat(service.getAnimalsByProduct(8)).containsExactly("DK-1", "DK-2");
        assertThat(service.getProductsByAnimal("DK-1")).containsExactly(product);
    }
}