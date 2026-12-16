package com.hotel.notification.repository;

import com.hotel.notification.dto.NotificationEvent;
import com.hotel.notification.entity.Notification;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@Repository
public class NotificationRepository {
    private static final Duration DELIVERY_LEASE = Duration.ofMinutes(2);
    private static final Map<String, String> DELIVERY_KEYS = Map.of(
        "#sent", "sent", "#owner", "deliveryOwner", "#lease", "deliveryLeaseUntil");

    public record DeliveryClaim(String owner, boolean alreadySent) {}

    private final DynamoDbClient dynamo;
    private final String table;
    private final boolean local;
    private boolean ready;

    public NotificationRepository(DynamoDbClient dynamo, @Value("${HOTEL_NOTIFICATION_TABLE:hotel-notifications}") String table,
                                  @Value("${AWS_ENDPOINT_URL:}") String endpoint) {
        this.dynamo = dynamo;
        this.table = table;
        local = !endpoint.isBlank();
    }

    private synchronized void prepareTable() {
        if (!local || ready) return;
        try {
            dynamo.createTable(r -> r.tableName(table).billingMode(BillingMode.PAY_PER_REQUEST)
                .attributeDefinitions(a -> a.attributeName("user").attributeType(ScalarAttributeType.S),
                                      a -> a.attributeName("event").attributeType(ScalarAttributeType.S))
                .keySchema(k -> k.attributeName("user").keyType(KeyType.HASH),
                           k -> k.attributeName("event").keyType(KeyType.RANGE)));
        } catch (ResourceInUseException e) {
            // A previous run already created the table.
        }
        try (var waiter = dynamo.waiter()) {
            waiter.waitUntilTableExists(r -> r.tableName(table));
        }
        ready = true;
    }

    public List<Notification> findForUser(long userId) {
        prepareTable();
        var query = QueryRequest.builder().tableName(table).keyConditionExpression("#u = :u")
            .expressionAttributeNames(Map.of("#u", "user"))
            .expressionAttributeValues(Map.of(":u", value(Long.toString(userId)))).consistentRead(true);
        var notifications = new ArrayList<Notification>();
        Map<String, AttributeValue> lastKey = Map.of();
        do {
            if (!lastKey.isEmpty()) query.exclusiveStartKey(lastKey);
            var page = dynamo.query(query.build());
            for (var item : page.items()) {
                notifications.add(new Notification(item.get("event").s(), item.get("title").s(), item.get("message").s(),
                    Instant.parse(item.get("at").s()), item.containsKey("readAt") ? item.get("readAt").s() : ""));
            }
            lastKey = page.lastEvaluatedKey();
        } while (!lastKey.isEmpty());
        return notifications.stream().sorted(Comparator.comparing(Notification::createdAt).reversed()).toList();
    }

    public Optional<String> markRead(long userId, String id) {
        prepareTable();
        try {
            var result = dynamo.updateItem(r -> r.tableName(table).key(key(Long.toString(userId), id))
                .conditionExpression("attribute_exists(#event)").expressionAttributeNames(Map.of("#event", "event"))
                .updateExpression("SET readAt = if_not_exists(readAt,:at)")
                .expressionAttributeValues(Map.of(":at", value(Instant.now().toString()))).returnValues(ReturnValue.ALL_NEW));
            return Optional.of(result.attributes().get("readAt").s());
        } catch (ConditionalCheckFailedException e) {
            return Optional.empty();
        }
    }

    public DeliveryClaim claimDelivery(NotificationEvent event) {
        prepareTable();
        var key = deliveryKey(event);
        var now = Instant.now();
        String owner = UUID.randomUUID().toString();
        var names = new HashMap<>(DELIVERY_KEYS);
        names.put("#at", "at");
        var values = new HashMap<>(Map.of(
            ":now", number(now.getEpochSecond()),
            ":until", number(now.plus(DELIVERY_LEASE).getEpochSecond()),
            ":owner", value(owner), ":unsent", AttributeValue.fromBool(false), ":at", value(now.toString())));
        String update = "SET #sent = if_not_exists(#sent, :unsent), #owner = :owner, #lease = :until, #at = if_not_exists(#at, :at)";
        if (!event.isOtp()) {
            names.put("#title", "title");
            names.put("#message", "message");
            values.put(":title", value(event.subject()));
            values.put(":message", value(event.message()));
            update += ", #title = if_not_exists(#title, :title), #message = if_not_exists(#message, :message)";
        }
        String claim = update;
        try {
            dynamo.updateItem(r -> r.tableName(table).key(key).updateExpression(claim)
                .conditionExpression("(attribute_not_exists(#sent) OR #sent = :unsent)"
                    + " AND (attribute_not_exists(#owner) OR #lease <= :now)")
                .expressionAttributeNames(names).expressionAttributeValues(values));
            return new DeliveryClaim(owner, false);
        } catch (ConditionalCheckFailedException unavailable) {
            var current = dynamo.getItem(r -> r.tableName(table).key(key).consistentRead(true)).item();
            var sent = current.get("sent");
            return new DeliveryClaim(null, sent != null && Boolean.TRUE.equals(sent.bool()));
        }
    }

    public void markSent(NotificationEvent event, String owner) {
        dynamo.updateItem(r -> r.tableName(table).key(deliveryKey(event))
            .conditionExpression("#owner = :owner")
            .updateExpression("SET #sent = :sent REMOVE #owner, #lease")
            .expressionAttributeNames(DELIVERY_KEYS)
            .expressionAttributeValues(Map.of(":owner", value(owner), ":sent", AttributeValue.fromBool(true))));
    }

    public void releaseDelivery(NotificationEvent event, String owner) {
        try {
            dynamo.updateItem(r -> r.tableName(table).key(deliveryKey(event))
                .conditionExpression("#owner = :owner")
                .updateExpression("REMOVE #owner, #lease")
                .expressionAttributeNames(Map.of("#owner", "deliveryOwner", "#lease", "deliveryLeaseUntil"))
                .expressionAttributeValues(Map.of(":owner", value(owner))));
        } catch (ConditionalCheckFailedException ownershipChanged) {
            // An expired owner never clears a new owner's claim.
        }
    }

    private static Map<String, AttributeValue> deliveryKey(NotificationEvent event) {
        return key(event.isOtp() ? "otp" : Long.toString(event.userId()), event.eventId());
    }

    private static Map<String, AttributeValue> key(String user, String event) {
        return Map.of("user", value(user), "event", value(event));
    }

    private static AttributeValue value(String value) { return AttributeValue.fromS(value); }

    private static AttributeValue number(long value) { return AttributeValue.fromN(Long.toString(value)); }
}
