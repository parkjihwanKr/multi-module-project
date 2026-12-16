package com.memecommerce.order.infra.stream.event.service;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.order.port.stream.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.stream.event.usecase.record.OrderOutboxStreamRecord;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderStreamEventServiceImplV1 implements OrderStreamEventServiceV1 {

  private static final String STATUS_PENDING = "PENDING";
  private static final Set<String> PUBLISHABLE_TYPES =
      Set.of(
          "ORDER_EXPIRE",
          "ORDER_PREPARE_COMPENSATE",
          "ORDER_CONFIRM_PAYMENT_FAILED",
          "ORDER_REFUND_REQUESTED",
          "ORDER_PAYMENT_PENDING",
          "ORDER_PAYMENT_CONFIRMED",
          "INVENTORY_RELEASE",
          "TYPE_PREPARE_COMPENSATE",
          "TYPE_CONFIRM_PAYMENT_FAILED",
          "TYPE_REFUND_REQUESTED",
          "TYPE_STATUS_REQUESTED");

  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final String expiryQueueUrl;
  private final java.time.Clock clock;
  private final java.util.function.Predicate<String> burstOrder;
  private final String burstQueueUrl;
  private final String burstExpiryQueueUrl;

  public OrderStreamEventServiceImplV1(String queueUrl, SqsEventPublisher publisher, String expiryQueueUrl, java.time.Clock clock) {
    this(queueUrl, publisher, expiryQueueUrl, clock, id -> false, null, null);
  }
  public OrderStreamEventServiceImplV1(String queueUrl, SqsEventPublisher publisher) {
    this(queueUrl, publisher, null, java.time.Clock.systemUTC());
  }

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    if (cmd == null || cmd.records() == null || cmd.records().isEmpty()) return;

    for (OrderOutboxStreamRecord r : cmd.records()) {
      if (r == null) continue;

      String id = r.id();
      String orderId = r.orderId();
      String type = r.type();
      String status = r.status();

      if (isBlank(id) || isBlank(orderId) || isBlank(type) || isBlank(status)) continue;

      if (!PUBLISHABLE_TYPES.contains(type)) continue;
      if (!STATUS_PENDING.equals(status)) continue;

      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of("id", id, "orderId", orderId, "type", type, "status", status);

      boolean burst = burstOrder.test(orderId);
      if ("ORDER_EXPIRE".equals(type)) {
        Object rawExpiry = payload.get("expiresAt");
        if (rawExpiry == null) throw OrderCustomException.invalidArgument("만료 시각이 없습니다.");
        long remaining = Long.parseLong(rawExpiry.toString()) - clock.millis();
        int delay = (int) Math.min(900L, Math.max(0L, (remaining + 999L) / 1000L));
        publisher.publishDelayed(burst ? required(burstExpiryQueueUrl) : expiryQueueUrl, payload, delay);
        continue;
      }
      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(burst ? required(burstQueueUrl) : queueUrl, payload, groupId, dedupId);
    }
  }

  private static String required(String value) { if (value == null || value.isBlank()) throw new IllegalStateException("Burst order queue configuration is required."); return value; }
  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
