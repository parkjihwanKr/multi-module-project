package com.memecommerce.platform.adapters.lambda.order.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.adapters.lambda.order.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RefundOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {
  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;

  public RefundOutboxStreamHandler() {
    this(PlatformWiring.orderOutboxProcessorService());
  }

  public RefundOutboxStreamHandler(OrderOutboxProcessorServiceV1 orderOutboxProcessorService) {
    if (orderOutboxProcessorService == null)
      throw new IllegalArgumentException("orderOutboxProcessorService is required");
    this.orderOutboxProcessorService = orderOutboxProcessorService;
  }

  // 환불 비동기 로직
  //  - orderOutboxProcessorService 으로 내린 이유 :
  //    외부 PG 호출/재고복구를 동기 트랜잭션에서 분리해, 재시도 가능 + 응답 지연 최소화
  //  - 동기적인 처리 안에서 Payment, Order는 Status만 변경 : REFUNDING
  //  - 비동기적으로는 아래와 같은 작업을 실행함.
  //    1. PG사 환불 요청
  //    2. Payment 상태를 REFUNDED로 수정 : 환불 완료 상태
  //    3. InventoryReservation.release() : 재고락 해방 - 재고에 대한 점유 해제
  //    4. Inventory.increase() : 위에서 해방된 재고양 만큼 다시 추가
  //    5. Order 상태를 REFUNDED로 수정 : 환불 완료 상태
  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      // TYPE_REFUND_REQUESTED
      PublishOrderOutboxToQueueCommand cmd
          = OrderOutboxStreamCommandConverter.toCommand(event);

      // 빈 이벤트면 그냥 종료
      if (cmd.records() == null || cmd.records().isEmpty()) return null;

      orderOutboxProcessorService.publishToQueue(cmd);
      return null;

    } catch (Exception e) {
      log.error("RefundOrderOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
