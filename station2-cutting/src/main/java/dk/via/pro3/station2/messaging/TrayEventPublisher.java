package dk.via.pro3.station2.messaging;

import dk.via.pro3.station2.model.Part;
import dk.via.pro3.station2.model.Tray;
import dk.via.pro3.station2.repository.TrayRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// closing a tray only saves it in our db. this job sends the closed trays to rabbitmq afterwards,
// so the cutting keeps working even when the network or rabbitmq is down
@Component
public class TrayEventPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(TrayEventPublisher.class);

    private final TrayRepository trayRepository;
    private final RabbitTemplate rabbitTemplate;

    public TrayEventPublisher(TrayRepository trayRepository, RabbitTemplate rabbitTemplate) {
        this.trayRepository = trayRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${station2.publish.delay:5000}")
    @Transactional
    public void sendClosedTrays() {
        for (Tray tray : trayRepository.findByClosedTrueAndPublishedFalse()) {
            try {
                rabbitTemplate.convertAndSend(MessagingConfig.TRAY_CLOSED_EXCHANGE, "", toEvent(tray));
                tray.setPublished(true);
                LOG.info("sent tray {} with {} parts", tray.getTrayId(), tray.getParts().size());
            } catch (AmqpException e) {
                // no connection, just try again next time
                LOG.warn("could not reach rabbitmq, tray {} will be sent later: {}", tray.getTrayId(), e.getMessage());
                return;
            }
        }
    }

    private static TrayClosedEvent toEvent(Tray tray) {
        List<TrayClosedEvent.PartInfo> parts = new ArrayList<>();
        for (Part part : tray.getParts()) {
            parts.add(new TrayClosedEvent.PartInfo(part.getPartId(), part.getAnimalRegistrationNumber(), part.getWeightKg()));
        }
        return new TrayClosedEvent(tray.getTrayId(), tray.getPartType(), tray.getMaxCapacityKg(), parts);
    }
}
