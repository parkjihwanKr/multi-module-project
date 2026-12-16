package com.memecommerce.order.app.prepare;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.app.prepare.policy.OrderQueueRetryPolicy;
import com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.service.prepare.ProductOrderMessageServiceV1;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOrderQueueApplicationServiceImplV1 implements ProductOrderQueueApplicationServiceV1 {
  private static final int MAX_RECEIVE_COUNT = 4;
  private final ProductOrderQueuePort productOrderQueuePort;
  private final Supplier<PrepareOrderApplicationServiceV1> applicationServiceSupplier;
  private final ProductOrderMessageServiceV1 messageService;

  public QueuedProductOrderStatus enqueue(PrepareOrderLineRequest request) {
    // 1) 단일 상품 요청을 검증한다.
    if (request.getItems().size() != 1 || !"PRODUCT".equals(request.getItems().get(0).getTargetType()))
      throw OrderCustomException.invalidArgument("상품 한 종류만 대기열에 접수할 수 있습니다.");
    // 2) 상품별 FIFO 대기열에 멱등 접수한다.
    try {
      return productOrderQueuePort.enqueue(QueuedProductOrder.of(request.getIdempotencyKey(),
          request.getOrderedSub(), request.getItems().get(0).getTargetId(), request.getRequestBody()));
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 대기열 접수에 실패했습니다.", exception);
    }
  }

  public Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub) {
    try {
      return productOrderQueuePort.getStatus(requestId, orderedSub);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 상태를 조회할 수 없습니다.", exception);
    }
  }

  public void consume(ConsumeProductOrderRequest request) {
    // 1) 메시지와 접수 상태를 확인한다.
    var order = messageService.readMessage(request.messageBody());
    var saved = getStatus(order.requestId(), order.orderedSub())
        .orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));
    // 2) 완료된 메시지는 주문을 다시 처리하지 않는다.
    if ("SUCCEEDED".equals(saved.status())) return;
    PrepareOrderLineResponse result;
    try {
      // 3) 상품 조회·주문 정책·재고 예약은 주문 준비 app에서 진행한다.
      result = applicationServiceSupplier.get().prepareLine(messageService.toRequest(order));
    } catch (BusinessException exception) {
      // 4) 확정된 업무 실패는 기록하고, 충돌·서버 오류는 재시도한다.
      boolean retryable = OrderQueueRetryPolicy.isRetryable(exception);
      if (!retryable || request.receiveCount() >= MAX_RECEIVE_COUNT)
        recordFailure(order, exception.getErrorCode());
      if (!retryable) return;
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      // 5) 마지막 수신에서도 실패하면 접수 실패와 재전달 상태를 남긴다.
      if (request.receiveCount() >= MAX_RECEIVE_COUNT) recordFailure(order, "PROCESSING_FAILED");
      throw OrderCustomException.operationFailed("주문 대기열 처리에 실패했습니다.", exception);
    }
    // 6) 주문 저장 후 접수 완료를 기록한다. 기록 실패 시 기존 주문으로 재시도한다.
    try {
      productOrderQueuePort.succeeded(order.requestId(), order.orderedSub(), result.getOrderId());
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 완료 기록에 실패했습니다.", exception);
    }
  }

  private void recordFailure(QueuedProductOrder order, String errorCode) {
    try {
      productOrderQueuePort.failed(order.requestId(), order.orderedSub(), errorCode);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 실패 기록에 실패했습니다.", exception);
    }
  }
}
