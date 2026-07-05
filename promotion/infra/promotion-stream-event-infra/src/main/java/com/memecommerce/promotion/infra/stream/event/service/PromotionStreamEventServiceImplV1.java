package com.memecommerce.promotion.infra.stream.event.service;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import com.memecommerce.promotion.infra.stream.event.mapper.PromotionMapAttr;
import com.memecommerce.promotion.port.stream.event.service.PromotionStreamEventServiceV1;
import com.memecommerce.promotion.port.stream.event.usecase.command.PublishPromotionOutboxToQueueCommand;
import com.memecommerce.promotion.port.stream.event.usecase.record.PromotionOutboxStreamRecord;
import java.util.Set;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionStreamEventServiceImplV1 implements PromotionStreamEventServiceV1 {
  private static final String STATUS_PENDING = "PENDING";
  private static final Set<String> PUBLISHABLE_TYPES =
      Set.of("PROMOTION_PREPARE", "PROMOTION_PAYMENT_CONFIRMED");

  private final String queueUrl;
  private final SqsEventPublisher publisher;

  @Override
  public void publishToQueue(PublishPromotionOutboxToQueueCommand cmd) {
    if (cmd == null || cmd.records() == null || cmd.records().isEmpty())
      return;

    for (PromotionOutboxStreamRecord r : cmd.records()) {
      if (r == null)
        continue;

      String id = r.id();
      String promotionId = r.promotionId();
      String type = r.type();
      String status = r.status();

      if (PromotionMapAttr.isBlank(id) || PromotionMapAttr.isBlank(promotionId)
          || PromotionMapAttr.isBlank(type) || PromotionMapAttr.isBlank(status))
        continue;

      if (!PUBLISHABLE_TYPES.contains(type)) {
        continue;
      }

      if (!STATUS_PENDING.equals(status))
        continue;

      //
      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "promotionId", promotionId,
            "type", type, "status", status);

      String groupId = SqsPublishTargets.group(type, promotionId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(queueUrl, payload, groupId, dedupId);
    }
  }
}
