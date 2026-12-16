package com.hotel.notification.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.client.builder.AwsClientBuilder;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class AwsClients {
    private final Region region;
    private final String endpoint;

    public AwsClients(@Value("${AWS_ENDPOINT_URL:}") String endpoint, @Value("${AWS_REGION:us-east-1}") String region) {
        this.endpoint = endpoint;
        this.region = Region.of(region);
    }

    private void configure(AwsClientBuilder<?,?> builder) {
        builder.region(region);
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")));
        }
    }

    @Bean DynamoDbClient dynamo() { var builder = DynamoDbClient.builder(); configure(builder); return builder.build(); }
    @Bean SnsClient sns() { var builder = SnsClient.builder(); configure(builder); return builder.build(); }
    @Bean SqsClient sqs() { var builder = SqsClient.builder(); configure(builder); return builder.build(); }
}
