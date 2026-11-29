package dk.via.pro3.slaughterhouse.messaging;

import dk.via.pro3.slaughterhouse.model.Animal;
import dk.via.pro3.slaughterhouse.repository.AnimalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AnimalEventPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(AnimalEventPublisher.class);
    private final AnimalRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public AnimalEventPublisher(AnimalRepository repository, RabbitTemplate rabbitTemplate) { this.repository = repository; this.rabbitTemplate = rabbitTemplate; }

    @Scheduled(fixedDelayString = "${station1.publish.delay:5000}")
    @Transactional
    public void sendRegisteredAnimals() {
        for (Animal animal : repository.findByPublishedFalse()) {
            try {
                rabbitTemplate.convertAndSend(MessagingConfig.ANIMAL_REGISTERED_EXCHANGE, "", new AnimalRegisteredEvent(animal.getRegistrationNumber(), animal.getSpecies(), animal.getWeightKg(), animal.getArrivalDate(), animal.getOrigin()));
                animal.setPublished(true);
            } catch (AmqpException e) {
                LOG.warn("could not publish animal {}, will retry: {}", animal.getRegistrationNumber(), e.getMessage());
                return;
            }
        }
    }
}