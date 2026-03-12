package dz.cn.kafka;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
public class Producer {

    @Resource
    protected KafkaTemplate<String,String> kafkaTemplate;

    @Value("${spring.kafka.topicName}")
    String topicName;

    public void kafkaSend(String key, String value) {
        CompletableFuture<SendResult<String, String>> send =
                kafkaTemplate.send(topicName, key, value);

        // 异步调用
        send.exceptionally(error -> {
            log.error("Kafka 消息发送失败，正在重新发送-" + key + ": " + error.getMessage());
            CompletableFuture<SendResult<String, String>> resend =
                    kafkaTemplate.send(topicName, key, value);
            try {
                // 同步调用，再次发送消息
                resend.get();
            } catch (Exception e) {
                log.error("Kafka 重发消息失败-" + key + ": " + e.getMessage());
            }
            return null;
        });
    }

}
