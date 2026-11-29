package dk.via.pro3.slaughterhouse.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingConfig {
    public static final String ANIMAL_REGISTERED_EXCHANGE = "animal.registered";
    public static final String TRACEABILITY_QUEUE = "traceability.animal-registered";

    @Bean public FanoutExchange animalRegisteredExchange() { return new FanoutExchange(ANIMAL_REGISTERED_EXCHANGE); }
    @Bean public Queue traceabilityAnimalQueue() { return new Queue(TRACEABILITY_QUEUE, true); }
    @Bean public Binding traceabilityAnimalBinding() { return BindingBuilder.bind(traceabilityAnimalQueue()).to(animalRegisteredExchange()); }
    @Bean public MessageConverter jsonMessageConverter() { return new JacksonJsonMessageConverter(); }
}
