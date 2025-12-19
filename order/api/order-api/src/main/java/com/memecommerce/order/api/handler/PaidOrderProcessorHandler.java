package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PaidOrderProcessorHandler implements RequestHandler<SQSEvent, Void> {

  private static final ObjectMapper OM = new ObjectMapper();
  private static final OrderPaidProcessorServiceV1 orderPaidProcessorService =
      OrderPorts.orderPaidProcessorService();

  static {
    // JavaTime 등 모듈 등록
    OM.findAndRegisterModules();
  }

  @Override
  public Void handleRequest(SQSEvent event, Context context) {
    long t0 = System.nanoTime();
    String awsRequestId = context.getAwsRequestId();

    log.info("[ORDER-PAID-PROCESSOR] start, records=" + event.getRecords().size()
        + ", awsRequestId=" + awsRequestId);

    boolean hasError = false;

    for (SQSEvent.SQSMessage record : event.getRecords()) {
      String messageId = record.getMessageId();
      try {
        String body = record.getBody();

        // body 전체 대신 프리뷰만 로그에 남김 (민감도/길이 보호)
        String preview = body;
        int maxLen = 512;
        if (preview != null && preview.length() > maxLen) {
          preview = preview.substring(0, maxLen) + "...(truncated)";
        }

        log.error("[ORDER-PAID-PROCESSOR] received messageId=" + messageId
            + ", bodyPreview=" + preview);

        // JSON → OrderMessageSpec.Paid
        OrderMessageSpec.Paid message =
            OM.readValue(body, OrderMessageSpec.Paid.class);

        // eventType 검사 (필요 없으면 제거 가능)
        if (!"ORDER_PAID".equals(message.getEventType())) {
          log.error("[ORDER-PAID-PROCESSOR] skip messageId=" + messageId
              + ", eventType=" + message.getEventType());
          continue;
        }

        long msgStart = System.nanoTime();

        // 실제 도메인 처리
        orderPaidProcessorService.process(message);

        long msgElapsedMs = (System.nanoTime() - msgStart) / 1_000_000L;

        log.info("[ORDER-PAID-PROCESSOR] done messageId=" + messageId
            + ", orderId=" + message.getOrderId()
            + ", productId=" + message.getProductId()
            + ", elapsedMs=" + msgElapsedMs);

      } catch (IllegalArgumentException iae) {
        log.error("[ORDER-PAID-PROCESSOR] {}", iae.getMessage());
      } catch (Exception e) {
        hasError = true;
        log.error("[ORDER-PAID-PROCESSOR] failed messageId=" + messageId
            + ", error=" + e.toString());
        // 여기서는 던지지 않고, 나머지 메시지도 계속 처리
      }
    }

    long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
    log.info("[ORDER-PAID-PROCESSOR] finished, awsRequestId=" + awsRequestId
        + ", elapsedMs=" + elapsedMs
        + ", hasError=" + hasError);

    // 배치 안에서 하나라도 실패가 있으면, 배치 전체를 재시도하게 함 (all-or-nothing 유지)
    if (hasError)
      throw new RuntimeException("One or more SQS records failed in batch");

    return null;
  }
}
