package ma.library.book.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    TopicExchange libraryExchange(@Value("${app.rabbitmq.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    Queue bookReturnedQueue(@Value("${app.rabbitmq.book-returned-queue}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Binding bookReturnedBinding(Queue bookReturnedQueue, TopicExchange libraryExchange,
                                @Value("${app.rabbitmq.book-returned-routing-key}") String routingKey) {
        return BindingBuilder.bind(bookReturnedQueue).to(libraryExchange).with(routingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
