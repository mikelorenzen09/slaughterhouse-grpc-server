package dk.via.pro3.traceability.messaging;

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
    public static final String ANIMAL_EXCHANGE = "animal.registered";
    public static final String TRAY_EXCHANGE = "tray.closed";
    public static final String PRODUCT_EXCHANGE = "product.packed";
    public static final String ANIMAL_QUEUE = "traceability.animal-registered";
    public static final String TRAY_QUEUE = "traceability.tray-closed";
    public static final String PRODUCT_QUEUE = "traceability.product-packed";
    @Bean public FanoutExchange animalExchange() { return new FanoutExchange(ANIMAL_EXCHANGE); }
    @Bean public FanoutExchange trayExchange() { return new FanoutExchange(TRAY_EXCHANGE); }
    @Bean public FanoutExchange productExchange() { return new FanoutExchange(PRODUCT_EXCHANGE); }
    @Bean public Queue animalQueue() { return new Queue(ANIMAL_QUEUE, true); }
    @Bean public Queue trayQueue() { return new Queue(TRAY_QUEUE, true); }
    @Bean public Queue productQueue() { return new Queue(PRODUCT_QUEUE, true); }
    @Bean public Binding animalBinding() { return BindingBuilder.bind(animalQueue()).to(animalExchange()); }
    @Bean public Binding trayBinding() { return BindingBuilder.bind(trayQueue()).to(trayExchange()); }
    @Bean public Binding productBinding() { return BindingBuilder.bind(productQueue()).to(productExchange()); }
    @Bean public MessageConverter jsonMessageConverter() { return new JacksonJsonMessageConverter(); }
}