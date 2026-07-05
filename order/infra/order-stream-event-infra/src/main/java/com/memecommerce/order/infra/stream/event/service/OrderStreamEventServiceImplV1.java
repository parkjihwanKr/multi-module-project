package com.memecommerce.order.infra.stream.event.service;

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
  private static final Set<String> PUBLISHABLE_TYPES = Set.of(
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

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    if (cmd == null || cmd.records() == null || cmd.records().isEmpty())
      return;

    for (OrderOutboxStreamRecord r : cmd.records()) {
      if (r == null)
        continue;

      String id = r.id();
      String orderId = r.orderId();
      String type = r.type();
      String status = r.status();

      if (isBlank(id) || isBlank(orderId) || isBlank(type) || isBlank(status))
        continue;

      if (!PUBLISHABLE_TYPES.contains(type))
        continue;
      if (!STATUS_PENDING.equals(status))
        continue;

      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "orderId", orderId,
            "type", type, "status", status);

      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(queueUrl, payload, groupId, dedupId);
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
