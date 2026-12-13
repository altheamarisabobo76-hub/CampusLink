package com.campuslink.messaging;

import com.rabbitmq.client.ConnectionFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Builds the RabbitMQ connection from a single hosted-broker URL
 * (for example {@code amqps://user:password@host/vhost} from CloudAMQP).
 *
 * <p>When {@code CAMPUSLINK_RABBIT_URL} is not set, Spring Boot's regular
 * {@code spring.rabbitmq.host/port/...} configuration is used instead.</p>
 */
@Configuration
@ConditionalOnExpression("'${app.rabbitmq.url:}'.trim().length() > 0")
public class RabbitUrlConfig {

    @Bean
    @Primary
    public CachingConnectionFactory rabbitConnectionFactory(
            @Value("${app.rabbitmq.url}") String url) {
        ConnectionFactory factory = new ConnectionFactory();
        try {
            factory.setUri(url.trim());
        } catch (Exception ex) {
            throw new IllegalStateException("CAMPUSLINK_RABBIT_URL is not a valid AMQP URL", ex);
        }
        return new CachingConnectionFactory(factory);
    }
}
