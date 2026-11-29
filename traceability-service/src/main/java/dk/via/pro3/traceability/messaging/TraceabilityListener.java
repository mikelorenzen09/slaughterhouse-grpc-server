package dk.via.pro3.traceability.messaging;

import dk.via.pro3.traceability.service.TraceabilityService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class TraceabilityListener {
    private final TraceabilityService service;
    public TraceabilityListener(TraceabilityService service) { this.service = service; }
    @RabbitListener(queues = MessagingConfig.ANIMAL_QUEUE) public void onAnimalRegistered(AnimalRegisteredEvent event) { service.receiveAnimal(event); }
    @RabbitListener(queues = MessagingConfig.TRAY_QUEUE) public void onTrayClosed(TrayClosedEvent event) { service.receiveTray(event); }
    @RabbitListener(queues = MessagingConfig.PRODUCT_QUEUE) public void onProductPacked(ProductPackedEvent event) { service.receiveProduct(event); }
}