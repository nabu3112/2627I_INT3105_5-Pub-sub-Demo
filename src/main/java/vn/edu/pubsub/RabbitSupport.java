package vn.edu.pubsub;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import java.util.concurrent.CountDownLatch;

public final class RabbitSupport {
    public static final String EXCHANGE = "dang-ky";

    private RabbitSupport() {}

    public static Connection connect() throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(System.getenv().getOrDefault("RABBITMQ_HOST", "localhost"));
        factory.setPort(Integer.parseInt(System.getenv().getOrDefault("RABBITMQ_PORT", "5672")));
        factory.setUsername(System.getenv().getOrDefault("RABBITMQ_USER", "guest"));
        factory.setPassword(System.getenv().getOrDefault("RABBITMQ_PASSWORD", "guest"));
        return factory.newConnection("publisher-subscriber-java");
    }

    public static void declareExchange(Channel channel) throws Exception {
        channel.exchangeDeclare(EXCHANGE, "fanout", true);
    }

    public static void publish(Channel channel, EventMessage event) throws Exception {
        declareExchange(channel);
        AMQP.BasicProperties properties = new AMQP.BasicProperties.Builder()
                .contentType("text/plain")
                .contentEncoding("UTF-8")
                .deliveryMode(2)
                .messageId(event.eventId())
                .build();
        channel.basicPublish(EXCHANGE, "", true, properties, event.toBytes());
    }

    public static void consume(String queueName, EventHandler handler) throws Exception {
        Connection connection = connect();
        Channel channel = connection.createChannel();
        declareExchange(channel);
        channel.queueDeclare(queueName, true, false, false, null);
        channel.queueBind(queueName, EXCHANGE, "");
        channel.basicQos(1);
        DeliverCallback callback = (consumerTag, delivery) -> {
            try {
                EventMessage event = EventMessage.fromBytes(delivery.getBody());
                handler.handle(event);
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            } catch (Exception e) {
                System.err.println("Xử lý lỗi; RabbitMQ sẽ gửi lại message: " + e.getMessage());
                channel.basicNack(delivery.getEnvelope().getDeliveryTag(), false, true);
            }
        };
        channel.basicConsume(queueName, false, callback, consumerTag -> {});
        System.out.println("Đang nghe queue '" + queueName + "'. Nhấn Ctrl+C để dừng.");
        new CountDownLatch(1).await();
    }

    @FunctionalInterface
    public interface EventHandler {
        void handle(EventMessage event) throws Exception;
    }
}
