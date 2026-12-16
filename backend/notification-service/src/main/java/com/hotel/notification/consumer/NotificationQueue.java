package com.hotel.notification.consumer;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

@Component
public class NotificationQueue {
    private final SqsClient sqs;
    private final SnsClient sns;
    private final String queueName;
    private final String configuredTopic;
    private final boolean local;
    private String queue;
    private String topic;

    public NotificationQueue(SqsClient sqs, SnsClient sns, @Value("${AWS_ENDPOINT_URL:}") String endpoint,
            @Value("${HOTEL_QUEUE_NAME:hotel-events}") String queueName,
            @Value("${HOTEL_TOPIC_ARN:}") String configuredTopic) {
        this.sqs = sqs;
        this.sns = sns;
        this.queueName = queueName;
        this.configuredTopic = configuredTopic;
        local = !endpoint.isBlank();
    }

    public void publish(String body) {
        queueUrl();
        sns.publish(r -> r.topicArn(topic).message(body));
    }

    public List<Message> receive() {
        String url = queueUrl();
        // Keep the receipt hidden beyond the two-minute delivery claim to allow for settlement.
        return sqs.receiveMessage(r -> r.queueUrl(url).maxNumberOfMessages(1).waitTimeSeconds(2).visibilityTimeout(150)).messages();
    }

    public void acknowledge(Message message) {
        String url = queueUrl();
        sqs.deleteMessage(r -> r.queueUrl(url).receiptHandle(message.receiptHandle()));
    }

    private synchronized String queueUrl() {
        if (queue != null) return queue;
        if (!local) {
            if (configuredTopic.isBlank()) throw new IllegalStateException("Configure HOTEL_TOPIC_ARN");
            topic = configuredTopic;
            queue = sqs.getQueueUrl(r -> r.queueName(queueName)).queueUrl();
            return queue;
        }
        String dlq = sqs.createQueue(r -> r.queueName(queueName+"-dlq")).queueUrl();
        String arn = queueArn(dlq);
        String url = sqs.createQueue(r -> r.queueName(queueName).attributes(Map.of(
            QueueAttributeName.VISIBILITY_TIMEOUT, "60", QueueAttributeName.MESSAGE_RETENTION_PERIOD, "3600",
            QueueAttributeName.REDRIVE_POLICY, "{\"deadLetterTargetArn\":\""+arn+"\",\"maxReceiveCount\":5}"))).queueUrl();
        topic = sns.createTopic(r -> r.name(queueName)).topicArn();
        String queueArn = queueArn(url);
        String policy = """
            {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"Service":"sns.amazonaws.com"},
              "Action":"sqs:SendMessage","Resource":"%s","Condition":{"ArnEquals":{"aws:SourceArn":"%s"}}}]}
            """.formatted(queueArn, topic);
        sqs.setQueueAttributes(r -> r.queueUrl(url).attributes(Map.of(QueueAttributeName.POLICY, policy)));
        sns.subscribe(r -> r.topicArn(topic).protocol("sqs").endpoint(queueArn).attributes(Map.of("RawMessageDelivery", "true")));
        queue = url;
        return queue;
    }

    private String queueArn(String url) {
        return sqs.getQueueAttributes(r -> r.queueUrl(url).attributeNames(QueueAttributeName.QUEUE_ARN))
            .attributes().get(QueueAttributeName.QUEUE_ARN);
    }
}
