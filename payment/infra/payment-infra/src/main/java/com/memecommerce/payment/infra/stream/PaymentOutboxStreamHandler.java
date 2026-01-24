package com.memecommerce.payment.infra.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.infra.publisher.SqsPaidEventPublisher;
import com.memecommerce.payment.infra.service.PaymentOutboxServiceImplV1;
import java.util.Map;
import lombok.RequiredArgsConstructor;

/**
 * DynamoDB Streams -> Outbox Processor
 * Trigger: payment-outbox-esm.yml (INSERT + PENDING + PAYMENT_CONFIRMED)
 *
 * 필수 안전장치:
 *  - NPE 방지: "CONST".equals(var)
 *  - 중복발행 방지: claim(PENDING->PROCESSING) 성공한 레코드만 publish
 */
@RequiredArgsConstructor
public class PaymentOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final PaymentOutboxServiceImplV1 paymentOutboxService;
  private final SqsPaidEventPublisher publisher;

  // Lambda runtime용 기본 생성자(예시)
  public PaymentOutboxStreamHandler() {
    throw new UnsupportedOperationException(
        "Wire dependencies via ServiceFactory/DI (PaymentOutboxRepository, PaidEventPublisher)");
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null) return null;

    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null) continue;

      Map<String, AttributeValue> newImage = null;

      try {
        // 0) INSERT만 처리
        String eventName = r.getEventName();
        if (!"INSERT".equals(eventName)) continue;

        newImage = (r.getDynamodb() != null) ? r.getDynamodb().getNewImage() : null;
        if (newImage == null || newImage.isEmpty()) continue;

        // 1) 필드 추출
        String id = s(newImage, "id");
        String eventType = s(newImage, "eventType");
        String status = s(newImage, "status");
        String orderId = s(newImage, "orderId");
        String paymentId = s(newImage, "paymentId");

        // 2) 필수값 검증(없으면 그냥 스킵 or 실패마킹 정책 중 택1)
        // 운영 안정성 기준: 필수값 누락이면 FAILED로 마킹하고 throw로 재시도/관측을 남기는 편 추천
        if (id == null || id.isBlank()
            || orderId == null || orderId.isBlank()
            || paymentId == null || paymentId.isBlank()) {
          // best-effort 실패 마킹 (PENDING인 경우만)
          try {
            paymentOutboxService.markFailedIfPending(newImage);
          } catch (Exception ignore) { /* ignore */ }
          throw new IllegalStateException("Outbox required fields missing (id/orderId/paymentId)");
        }

        // 3) 방어적 필터 (NPE 방지 형태로 비교)
        if (!PaymentOutboxEventType.PAYMENT_CONFIRMED.getCode().equals(eventType)) continue;
        if (!PaymentOutboxStatus.PENDING.getCode().equals(status)) continue;

        // 4) (중요) 선점(claim): PENDING -> PROCESSING (조건부 + ver)
        //    - true: 내가 처리 담당
        //    - false: 누가 이미 처리중/완료 -> 조용히 skip
        boolean claimed = paymentOutboxService.markProcessingIfPending(newImage);
        if (!claimed) continue;

        // 5) 이벤트 발행 (PAID 후속처리)
        publisher.publishOrderPaid(orderId, paymentId, id);

        // 6) DONE 처리: PROCESSING -> DONE (조건부 + ver)
        //    - updated=false여도 이미 DONE 처리된 경합이면 멱등으로 OK
        paymentOutboxService.markDoneIfProcessing(newImage);

      } catch (Exception e) {
        // 실패 처리: 가능한 경우 PROCESSING(or PENDING) -> FAILED best-effort
        try {
          if (newImage != null && !newImage.isEmpty()) {
            // 선점 이후 실패면 PROCESSING 기준으로 실패 마킹
            // 선점 전에 터진 경우면 PENDING 기준 실패 마킹 (둘 다 제공하면 더 좋음)
            try {
              paymentOutboxService.markFailedIfProcessing(newImage);
            } catch (Exception ignore1) {
              // 아직 PENDING일 수도 있으니 fallback
              try {
                paymentOutboxService.markFailedIfPending(newImage);
              } catch (Exception ignore2) { /* ignore */ }
            }
          }
        } catch (Exception ignore) {
          // ignore
        }

        // throw -> Lambda 재시도(ESM 기준). 필요시 DLQ로도 흘러감.
        throw new RuntimeException("PaymentOutboxStreamHandler failed", e);
      }
    }

    return null;
  }

  private static String s(Map<String, AttributeValue> img, String k) {
    AttributeValue v = (img == null) ? null : img.get(k);
    return (v == null) ? null : v.getS();
  }
}
