package dk.via.pro3.station3;

import dk.via.pro3.station3.messaging.MessagingConfig;
import dk.via.pro3.station3.messaging.ProductPackedEvent;
import dk.via.pro3.station3.messaging.TrayClosedEvent;
import dk.via.pro3.station3.messaging.TrayClosedListener;
import dk.via.pro3.station3.service.PackingService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class TrayClosedListenerTests {
    private final PackingService service = mock(PackingService.class);
    private final TrayClosedListener listener = new TrayClosedListener(service);
    private final MessageConverter converter = new MessagingConfig().jsonMessageConverter();

    private final TrayClosedEvent event = new TrayClosedEvent(5, "LEG", new BigDecimal("20"),
            List.of(new TrayClosedEvent.PartInfo(11, "DK-1", new BigDecimal("9.5"))));

    @Test
    void listenerHandsTheTrayToTheService() {
        when(service.receiveTray(event)).thenReturn(true);

        listener.onTrayClosed(event);

        verify(service).receiveTray(event);
    }

    @Test
    void invalidMessageIsDroppedNotRetried() {
        when(service.receiveTray(event)).thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "bad"));

        assertThatThrownBy(() -> listener.onTrayClosed(event)).isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }

    @Test
    void station2JsonBecomesStation3Event() {
        String json = "{\"trayId\":5,\"partType\":\"LEG\",\"maxCapacityKg\":20,"
                + "\"parts\":[{\"partId\":11,\"animalRegistrationNumber\":\"DK-1\",\"weightKg\":9.5}]}";
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "dk.via.pro3.station2.messaging.TrayClosedEvent");
        props.setInferredArgumentType(TrayClosedEvent.class);

        Object converted = converter.fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), props));

        assertThat(converted).isEqualTo(event);
    }

    @Test
    void productPackedIsSentAsPlainJson() {
        ProductPackedEvent packed = new ProductPackedEvent(7, "SAME_TYPE", "LEG package", LocalDate.of(2026, 11, 29),
                List.of(5), List.of(new ProductPackedEvent.PartInfo(11, 5, "DK-1", "LEG", new BigDecimal("9.5"))));

        String json = new String(converter.toMessage(packed, new MessageProperties()).getBody(), StandardCharsets.UTF_8);

        assertThat(json).contains("\"packagedDate\":\"2026-11-29\"", "\"animalRegistrationNumber\":\"DK-1\"");
    }
}
