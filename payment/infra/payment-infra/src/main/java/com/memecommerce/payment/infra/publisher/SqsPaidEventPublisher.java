package com.memecommerce.payment.infra.publisher;

import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.sqs.SqsEventPublisher;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import java.util.Objects;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Payment 도메인: "Order PAID" 이벤트를 SQS로 발행
 * - 이벤트 DTO는 payment 모듈에 유지
 * - SQS 전송 공통 로직은 platform:adapters:core로 위임
 */
public class SqsPaidEventPublisher {

  private final String queueUrl;
  private final SqsEventPublisher sqsPublisher;

  public SqsPaidEventPublisher(String queueUrl) {
    this(queueUrl,
        new SqsEventPublisher(
            SqsClient.builder().build(),
            JsonMapperFactory.defaultMapper()));
  }

  // DI/테스트용
  public SqsPaidEventPublisher(String queueUrl, SqsEventPublisher sqsPublisher) {
    if (queueUrl == null || queueUrl.isBlank())
      throw new IllegalArgumentException("queueUrl is required");
    this.queueUrl = queueUrl;
    this.sqsPublisher = Objects.requireNonNull(sqsPublisher, "sqsPublisher is required");
  }

  /**
   * 기존 publishOrderPaid 시그니처를 유지한다고 가정
   * - FIFO: groupId=ORDER_PAID#{orderId}, dedupId={outboxId} 같은 규칙을 사용
   */
  public void publishOrderPaid(String orderId, String paymentId, String outboxId) {
    if (orderId == null || orderId.isBlank())
      throw new IllegalArgumentException("orderId is required");
    if (paymentId == null || paymentId.isBlank())
      throw new IllegalArgumentException("paymentId is required");
    if (outboxId == null || outboxId.isBlank())
      throw new IllegalArgumentException("outboxId is required");

    OrderPaidEvent ev = OrderPaidEvent.of(orderId, paymentId, outboxId);

    // FIFO면 group/dedup 필요
    String groupId = SqsPublishTargets.group("ORDER_PAID#", orderId);
    String dedupId = SqsPublishTargets.dedup(outboxId);

    sqsPublisher.publish(queueUrl, ev, groupId, dedupId);
  }
}
