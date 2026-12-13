package com.campuslink.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMQConfig {

    public static final String EXCHANGE = "campuslink.events";
    public static final String DEAD_LETTER_EXCHANGE = "campuslink.events.dlx";
    public static final String NOTIFICATION_QUEUE = "campuslink.notification.queue";
    public static final String DEAD_LETTER_QUEUE = "campuslink.notification.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "notification.dead";

    public static final List<String> ROUTING_KEYS = List.of(
            "grade.posted",
            "grade.updated",
            "announcement.created",
            "announcement.updated",
            "student.registered",
            "student.profile.updated",
            "attendance.submitted",
            "attendance.updated",
            "schedule.updated",
            "enrollment.created",
            "enrollment.bulk-created",
            "enrollment.updated",
            "enrollment.removed",
            "user.login"
    );

    @Bean
    public TopicExchange campusLinkExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange campusLinkDeadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding deadLetterBinding(Queue notificationDeadLetterQueue,
                                     DirectExchange campusLinkDeadLetterExchange) {
        return BindingBuilder.bind(notificationDeadLetterQueue)
                .to(campusLinkDeadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public Declarables notificationBindings(Queue notificationQueue, TopicExchange campusLinkExchange) {
        List<Binding> bindings = ROUTING_KEYS.stream()
                .map(key -> BindingBuilder.bind(notificationQueue).to(campusLinkExchange).with(key))
                .toList();
        return new Declarables(bindings);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin rabbitAdmin = new RabbitAdmin(connectionFactory);
        rabbitAdmin.setAutoStartup(true);
        return rabbitAdmin;
    }
}
