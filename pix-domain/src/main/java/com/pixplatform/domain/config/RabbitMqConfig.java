package com.pixplatform.domain.config;

import com.pixplatform.domain.messaging.PixQueues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMqConfig {

    @Bean
    public DirectExchange pixExchange() {
        return new DirectExchange(PixQueues.EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange pixDeadLetterExchange() {
        return new DirectExchange(PixQueues.DLX, true, false);
    }

    @Bean
    public Queue pixProcessQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", PixQueues.DLX);
        args.put("x-dead-letter-routing-key", PixQueues.DLQ_ROUTING_KEY);
        return QueueBuilder.durable(PixQueues.QUEUE).withArguments(args).build();
    }

    @Bean
    public Queue pixDeadLetterQueue() {
        return QueueBuilder.durable(PixQueues.DLQ).build();
    }

    @Bean
    public Binding pixProcessBinding(Queue pixProcessQueue, DirectExchange pixExchange) {
        return BindingBuilder.bind(pixProcessQueue).to(pixExchange).with(PixQueues.ROUTING_KEY);
    }

    @Bean
    public Binding pixDeadLetterBinding(Queue pixDeadLetterQueue, DirectExchange pixDeadLetterExchange) {
        return BindingBuilder.bind(pixDeadLetterQueue).to(pixDeadLetterExchange).with(PixQueues.DLQ_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
