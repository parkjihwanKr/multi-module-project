package com.memecommerce.order.infra.stream.event.service;

import com.memecommerce.order.infra.ddb.mapper.OrderMapAttr;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.stream.event.repository.OrderStreamEventDdbAdapterV1;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.order.port.stream.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.stream.event.usecase.record.OrderOutboxStreamRecord;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderStreamEventServiceImplV1 implements OrderStreamEventServiceV1 {

  private final Clock clock;
  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final OrderStreamEventDdbAdapterV1 adapter;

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

      if (OrderMapAttr.isBlank(id) || OrderMapAttr.isBlank(orderId)
          || OrderMapAttr.isBlank(type) || OrderMapAttr.isBlank(status))
        continue;

      try {
        OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }

      OrderOutboxStatus st;
      try {
        st = OrderOutboxStatus.from(status);
      } catch (Exception ignore) {
        continue;
      }
      if (st != OrderOutboxStatus.PENDING)
        continue;

      //
      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "orderId", orderId,
            "type", type, "status", status);

      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(queueUrl, payload, groupId, dedupId);

      adapter.markOutboxPublished(id, Instant.now(clock));
    }
  }
}
