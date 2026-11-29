package dk.via.pro3.station3;

import dk.via.pro3.station3.dto.ProductDTO;
import dk.via.pro3.station3.dto.ProductRequest;
import dk.via.pro3.station3.messaging.TrayClosedEvent;
import dk.via.pro3.station3.model.Part;
import dk.via.pro3.station3.model.Product;
import dk.via.pro3.station3.model.Tray;
import dk.via.pro3.station3.repository.PartRepository;
import dk.via.pro3.station3.repository.ProductRepository;
import dk.via.pro3.station3.repository.TrayRepository;
import dk.via.pro3.station3.service.PackingServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PackingServiceTests {
    private final TrayRepository trayRepository = mock(TrayRepository.class);
    private final PartRepository partRepository = mock(PartRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final PackingServiceImpl service = new PackingServiceImpl(trayRepository, partRepository,
            productRepository, List.of("leg", "SHOULDER", "LOIN", "BELLY", "RIB"));

    @Test
    void newTrayIsStoredWithItsParts() {
        TrayClosedEvent event = new TrayClosedEvent(5, " leg ", new BigDecimal("20"), List.of(
                new TrayClosedEvent.PartInfo(11, "DK-1", new BigDecimal("9.5")),
                new TrayClosedEvent.PartInfo(12, "DK-2", new BigDecimal("8"))));

        assertThat(service.receiveTray(event)).isTrue();

        verify(trayRepository).save(argThat(tray -> tray.getTrayId() == 5
                && tray.getPartType().equals("LEG")
                && tray.getReceivedAt() != null
                && tray.getParts().size() == 2
                && tray.getParts().getFirst().getPartType().equals("LEG")
                && tray.getParts().getFirst().getTray() == tray
                && tray.getParts().getLast().getAnimalRegistrationNumber().equals("DK-2")));
    }

    @Test
    void sameTrayReceivedTwiceIsStoredOnce() {
        when(trayRepository.existsById(5)).thenReturn(true);

        boolean stored = service.receiveTray(new TrayClosedEvent(5, "LEG", BigDecimal.TEN,
                List.of(new TrayClosedEvent.PartInfo(11, "DK-1", BigDecimal.ONE))));

        assertThat(stored).isFalse();
        verify(trayRepository, never()).save(any());
    }

    @Test
    void invalidTrayIsRejected() {
        BigDecimal w = BigDecimal.ONE;
        for (TrayClosedEvent bad : List.of(
                new TrayClosedEvent(null, "LEG", w, List.of(new TrayClosedEvent.PartInfo(1, "DK-1", w))),
                new TrayClosedEvent(1, " ", w, List.of(new TrayClosedEvent.PartInfo(1, "DK-1", w))),
                new TrayClosedEvent(1, "LEG", w, List.of()),
                new TrayClosedEvent(1, "LEG", w, null),
                new TrayClosedEvent(1, "LEG", w, List.of(new TrayClosedEvent.PartInfo(null, "DK-1", w))),
                new TrayClosedEvent(1, "LEG", w, List.of(new TrayClosedEvent.PartInfo(1, " ", w))),
                new TrayClosedEvent(1, "LEG", w, List.of(new TrayClosedEvent.PartInfo(1, "DK-1", BigDecimal.ZERO))))) {
            assertStatus(() -> service.receiveTray(bad), HttpStatus.BAD_REQUEST);
        }
        verifyNoInteractions(trayRepository);
    }

    @Test
    void sameTypePackageFromTwoTraysAndTwoAnimals() {
        List<Part> parts = List.of(part(1, 10, "DK-1", "LEG", "4.5"), part(2, 20, "DK-2", "LEG", "5.25"));
        givenParts(parts);

        ProductDTO product = service.packProduct(new ProductRequest("same_type", null, List.of(2, 1)));

        assertThat(product.productId()).isEqualTo(100);
        assertThat(product.productType()).isEqualTo("SAME_TYPE");
        assertThat(product.name()).isEqualTo("LEG package");
        assertThat(product.totalWeightKg()).isEqualByComparingTo("9.75");
        assertThat(product.packagedDate()).isNotNull();
        assertThat(product.trayIds()).containsExactly(10, 20);
        assertThat(product.animalRegistrationNumbers()).containsExactly("DK-1", "DK-2");
        assertThat(parts).allMatch(p -> p.getProduct().getProductId() == 100);
        verify(productRepository).save(argThat(p -> !p.isPublished()));
        verify(partRepository).saveAll(parts);
    }

    @Test
    void sameTypeWithMixedTypesIsRejected() {
        givenParts(List.of(part(1, 10, "DK-1", "LEG", "4"), part(2, 20, "DK-1", "RIB", "3")));

        assertStatus(() -> service.packProduct(new ProductRequest("SAME_TYPE", null, List.of(1, 2))),
                HttpStatus.BAD_REQUEST);
        verify(productRepository, never()).save(any());
    }

    @Test
    void halfAnimalFromTwoAnimalsIsPacked() {
        givenParts(halfAnimal());

        ProductDTO product = service.packProduct(new ProductRequest("HALF_ANIMAL", "Half pig", List.of(1, 2, 3, 4, 5)));

        assertThat(product.productType()).isEqualTo("HALF_ANIMAL");
        assertThat(product.name()).isEqualTo("Half pig");
        assertThat(product.animalRegistrationNumbers()).containsExactly("DK-1", "DK-2");
        assertThat(product.trayIds()).containsExactly(10, 20, 30, 40, 50);
        assertThat(product.parts()).hasSize(5);
    }

    @Test
    void halfAnimalWithAMissingTypeIsRejected() {
        givenParts(halfAnimal().subList(0, 4));

        assertStatus(() -> service.packProduct(new ProductRequest("HALF_ANIMAL", null, List.of(1, 2, 3, 4))),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void halfAnimalWithATypeTwiceIsRejected() {
        List<Part> parts = new ArrayList<>(halfAnimal().subList(0, 4));
        parts.add(part(6, 60, "DK-3", "LEG", "4"));
        givenParts(parts);

        assertStatus(() -> service.packProduct(new ProductRequest("HALF_ANIMAL", null, List.of(1, 2, 3, 4, 6))),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownPartGives404() {
        givenParts(List.of(part(1, 10, "DK-1", "LEG", "4")));

        assertStatus(() -> service.packProduct(new ProductRequest("SAME_TYPE", null, List.of(1, 99))),
                HttpStatus.NOT_FOUND);
    }

    @Test
    void partAlreadyPackedGives409() {
        Part packed = part(1, 10, "DK-1", "LEG", "4");
        packed.setProduct(new Product());
        givenParts(List.of(packed));

        assertStatus(() -> service.packProduct(new ProductRequest("SAME_TYPE", null, List.of(1))),
                HttpStatus.CONFLICT);
        verify(productRepository, never()).save(any());
    }

    @Test
    void badPackRequestsNeverReachTheDatabase() {
        for (ProductRequest bad : List.of(
                new ProductRequest(null, null, List.of(1)),
                new ProductRequest("WHOLE_COW", null, List.of(1)),
                new ProductRequest("SAME_TYPE", null, null),
                new ProductRequest("SAME_TYPE", null, List.of()),
                new ProductRequest("SAME_TYPE", null, List.of(1, 1)),
                new ProductRequest("SAME_TYPE", "X".repeat(256), List.of(1)))) {
            assertStatus(() -> service.packProduct(bad), HttpStatus.BAD_REQUEST);
        }
        verifyNoInteractions(partRepository, productRepository);
    }

    private void givenParts(List<Part> parts) {
        when(partRepository.findByPartIdInOrderByPartId(any())).thenReturn(parts);
        when(productRepository.save(any(Product.class))).thenAnswer(call -> {
            Product p = call.getArgument(0);
            p.setProductId(100);
            return p;
        });
    }

    private static List<Part> halfAnimal() {
        return List.of(part(1, 10, "DK-1", "LEG", "9"), part(2, 20, "DK-1", "SHOULDER", "7"),
                part(3, 30, "DK-2", "LOIN", "6"), part(4, 40, "DK-2", "BELLY", "5"), part(5, 50, "DK-1", "RIB", "4"));
    }

    private static Part part(int partId, int trayId, String animal, String type, String kg) {
        Tray tray = new Tray();
        tray.setTrayId(trayId);
        tray.setPartType(type);
        Part part = new Part();
        part.setPartId(partId);
        part.setTray(tray);
        part.setAnimalRegistrationNumber(animal);
        part.setPartType(type);
        part.setWeightKg(new BigDecimal(kg));
        return part;
    }

    private static void assertStatus(Executable call, HttpStatus status) {
        assertThatThrownBy(call::execute)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(status));
    }
}
