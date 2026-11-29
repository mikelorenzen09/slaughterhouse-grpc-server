package dk.via.pro3.station2;

import dk.via.pro3.station2.messaging.MessagingConfig;
import dk.via.pro3.station2.messaging.TrayClosedEvent;
import dk.via.pro3.station2.messaging.TrayEventPublisher;
import dk.via.pro3.station2.model.Part;
import dk.via.pro3.station2.model.Tray;
import dk.via.pro3.station2.repository.TrayRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.net.ConnectException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// pretend the network is down, the mock throws the same exception as a real RabbitTemplate would
class TrayEventPublisherTests {
    private final TrayRepository trayRepository = mock(TrayRepository.class);
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final TrayEventPublisher publisher = new TrayEventPublisher(trayRepository, rabbitTemplate);

    @Test
    void trayIsSentLaterWhenRabbitIsBackUp() {
        Tray tray = new Tray();
        tray.setTrayId(3);
        tray.setPartType("LEG");
        tray.setMaxCapacityKg(new BigDecimal("20"));
        tray.setClosed(true);
        Part part = new Part();
        part.setPartId(11);
        part.setAnimalRegistrationNumber("DK-1");
        part.setPartType("LEG");
        part.setWeightKg(new BigDecimal("9.5"));
        part.setTray(tray);
        tray.getParts().add(part);
        when(trayRepository.findByClosedTrueAndPublishedFalse()).thenReturn(List.of(tray));

        // rabbit down
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        publisher.sendClosedTrays();
        assertThat(tray.isPublished()).isFalse();

        // rabbit up again
        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        publisher.sendClosedTrays();
        assertThat(tray.isPublished()).isTrue();

        TrayClosedEvent expected = new TrayClosedEvent(3, "LEG", new BigDecimal("20"),
                List.of(new TrayClosedEvent.PartInfo(11, "DK-1", new BigDecimal("9.5"))));
        verify(rabbitTemplate, times(2)).convertAndSend(eq(MessagingConfig.TRAY_CLOSED_EXCHANGE), eq(""), eq(expected));
    }

    @Test
    void nothingIsSentWhenNoTraysAreClosed() {
        when(trayRepository.findByClosedTrueAndPublishedFalse()).thenReturn(List.of());

        publisher.sendClosedTrays();

        verifyNoInteractions(rabbitTemplate);
    }
}
