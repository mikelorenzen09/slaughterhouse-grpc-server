package dk.via.pro3.station3.messaging;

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
    public static final String TRAY_CLOSED_EXCHANGE = "tray.closed";
    public static final String PACKING_QUEUE = "packing.tray-closed";
    public static final String PRODUCT_PACKED_EXCHANGE = "product.packed";
    public static final String TRACEABILITY_QUEUE = "traceability.product-packed";

    @Bean
    public FanoutExchange trayClosedExchange() {
        return new FanoutExchange(TRAY_CLOSED_EXCHANGE);
    }

    @Bean
    public Queue packingQueue() {
        return new Queue(PACKING_QUEUE, true);
    }

    @Bean
    public Binding packingBinding() {
        return BindingBuilder.bind(packingQueue()).to(trayClosedExchange());
    }

    @Bean
    public FanoutExchange productPackedExchange() {
        return new FanoutExchange(PRODUCT_PACKED_EXCHANGE);
    }

    @Bean
    public Queue traceabilityQueue() {
        return new Queue(TRACEABILITY_QUEUE, true);
    }

    @Bean
    public Binding traceabilityBinding() {
        return BindingBuilder.bind(traceabilityQueue()).to(productPackedExchange());
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
