package dk.via.pro3.station3;

import dk.via.pro3.station3.messaging.MessagingConfig;
import dk.via.pro3.station3.messaging.ProductEventPublisher;
import dk.via.pro3.station3.messaging.ProductPackedEvent;
import dk.via.pro3.station3.model.Part;
import dk.via.pro3.station3.model.Product;
import dk.via.pro3.station3.model.ProductType;
import dk.via.pro3.station3.model.Tray;
import dk.via.pro3.station3.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.net.ConnectException;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProductEventPublisherTests {
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final ProductEventPublisher publisher = new ProductEventPublisher(productRepository, rabbitTemplate);

    @Test
    void productIsSentLaterWhenRabbitIsBackUp() {
        Product product = product();
        when(productRepository.findByPublishedFalse()).thenReturn(List.of(product));

        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        publisher.sendPackedProducts();
        assertThat(product.isPublished()).isFalse();

        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        publisher.sendPackedProducts();
        assertThat(product.isPublished()).isTrue();

        ProductPackedEvent expected = new ProductPackedEvent(7, "HALF_ANIMAL", "Half pig", LocalDate.of(2026, 11, 29),
                List.of(1, 4), List.of(
                new ProductPackedEvent.PartInfo(11, 4, "DK-2", "LEG", new BigDecimal("9")),
                new ProductPackedEvent.PartInfo(12, 1, "DK-1", "RIB", new BigDecimal("4"))));
        verify(rabbitTemplate, times(2))
                .convertAndSend(eq(MessagingConfig.PRODUCT_PACKED_EXCHANGE), eq(""), eq(expected));
    }

    @Test
    void nothingIsSentWhenEverythingIsPublished() {
        when(productRepository.findByPublishedFalse()).thenReturn(List.of());

        publisher.sendPackedProducts();

        verifyNoInteractions(rabbitTemplate);
    }

    private static Product product() {
        Product product = new Product();
        product.setProductId(7);
        product.setProductType(ProductType.HALF_ANIMAL);
        product.setName("Half pig");
        product.setPackagedDate(LocalDate.of(2026, 11, 29));
        product.getParts().add(part(11, 4, "DK-2", "LEG", "9", product));
        product.getParts().add(part(12, 1, "DK-1", "RIB", "4", product));
        return product;
    }

    private static Part part(int partId, int trayId, String animal, String type, String kg, Product product) {
        Tray tray = new Tray();
        tray.setTrayId(trayId);
        Part part = new Part();
        part.setPartId(partId);
        part.setTray(tray);
        part.setAnimalRegistrationNumber(animal);
        part.setPartType(type);
        part.setWeightKg(new BigDecimal(kg));
        part.setProduct(product);
        return part;
    }
}
