package dk.via.pro3.station2.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// rabbitmq setup, spring creates these on the broker the first time it connects
@Configuration
public class MessagingConfig {
    public static final String TRAY_CLOSED_EXCHANGE = "tray.closed";
    public static final String PACKING_QUEUE = "packing.tray-closed";
    public static final String TRACEABILITY_QUEUE = "traceability.tray-closed";

    // fanout = every queue bound to it gets a copy (station 3 and the recall/traceability side)
    @Bean
    public FanoutExchange trayClosedExchange() {
        return new FanoutExchange(TRAY_CLOSED_EXCHANGE);
    }

    // durable so the messages are still there if rabbitmq restarts
    @Bean
    public Queue packingQueue() {
        return new Queue(PACKING_QUEUE, true);
    }

    @Bean
    public Queue traceabilityQueue() {
        return new Queue(TRACEABILITY_QUEUE, true);
    }

    @Bean
    public Binding packingBinding() {
        return BindingBuilder.bind(packingQueue()).to(trayClosedExchange());
    }

    @Bean
    public Binding traceabilityBinding() {
        return BindingBuilder.bind(traceabilityQueue()).to(trayClosedExchange());
    }

    // send json, not java serialization
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
