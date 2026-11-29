package dk.via.pro3.station3.messaging;

import dk.via.pro3.station3.model.Part;
import dk.via.pro3.station3.model.Product;
import dk.via.pro3.station3.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class ProductEventPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(ProductEventPublisher.class);

    private final ProductRepository productRepository;
    private final RabbitTemplate rabbitTemplate;

    public ProductEventPublisher(ProductRepository productRepository, RabbitTemplate rabbitTemplate) {
        this.productRepository = productRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${station3.publish.delay:5000}")
    @Transactional
    public void sendPackedProducts() {
        for (Product product : productRepository.findByPublishedFalse()) {
            try {
                rabbitTemplate.convertAndSend(MessagingConfig.PRODUCT_PACKED_EXCHANGE, "", toEvent(product));
                product.setPublished(true);
                LOG.info("sent product {} with {} parts", product.getProductId(), product.getParts().size());
            } catch (AmqpException e) {
                LOG.warn("could not reach rabbitmq, product {} will be sent later: {}",
                        product.getProductId(), e.getMessage());
                return;
            }
        }
    }

    static ProductPackedEvent toEvent(Product product) {
        List<ProductPackedEvent.PartInfo> parts = product.getParts().stream()
                .map(ProductEventPublisher::toInfo).toList();
        List<Integer> trayIds = parts.stream().map(ProductPackedEvent.PartInfo::trayId).distinct().sorted().toList();
        return new ProductPackedEvent(product.getProductId(), product.getProductType().name(), product.getName(),
                product.getPackagedDate(), trayIds, parts);
    }

    private static ProductPackedEvent.PartInfo toInfo(Part part) {
        return new ProductPackedEvent.PartInfo(part.getPartId(), part.getTray().getTrayId(),
                part.getAnimalRegistrationNumber(), part.getPartType(), part.getWeightKg());
    }
}
