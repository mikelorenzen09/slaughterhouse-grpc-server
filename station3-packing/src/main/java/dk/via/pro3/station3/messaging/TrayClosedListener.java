package dk.via.pro3.station3.messaging;

import dk.via.pro3.station3.service.PackingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class TrayClosedListener {
    private static final Logger LOG = LoggerFactory.getLogger(TrayClosedListener.class);

    private final PackingService packingService;

    public TrayClosedListener(PackingService packingService) {
        this.packingService = packingService;
    }

    @RabbitListener(queues = MessagingConfig.PACKING_QUEUE)
    public void onTrayClosed(TrayClosedEvent event) {
        try {
            boolean stored = packingService.receiveTray(event);
            LOG.info(stored ? "received tray {}" : "tray {} was already received", event.trayId());
        } catch (ResponseStatusException e) {
            throw new AmqpRejectAndDontRequeueException("invalid tray message: " + e.getReason(), e);
        }
    }
}
