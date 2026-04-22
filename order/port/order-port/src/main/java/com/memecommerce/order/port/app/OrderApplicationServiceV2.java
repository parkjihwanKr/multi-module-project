package com.memecommerce.order.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;
import com.memecommerce.order.port.usecase.general.result.CreateOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

public interface OrderApplicationServiceV2 {
  /**
   * Prepare : orderId, IdempotencyKey를 반환해주는 목적에서 아래로 변경
   * Checkout : Prepare + Create 메서드 역할을 같이 해주는 역할로 변경
   *  - 네트워크 비용 증가 :
   *      v1 : Prepare, Create의 네트워크 왕복 비용 두 배 발생
   *      v2 : Checkout 통합으로 왕복 비용 감소
   *  - IdempotencyKey 생성 변경 :
   *      v1 : 서버에서 직접 멱등성 키 생성 후, 만들어준 뒤, Client에서 해당 키를 받아 검증
   *      v2 : Client에서 멱등성 키 생성 후, prefix를 서버에서 추가한 버전으로 변경
   * */
  @Deprecated
  PrepareOrderResponse prepare(PrepareOrderRequest request);
  CheckoutOrderResponse checkout(CheckoutOrderRequest request);
  @Deprecated
  CreateOrderResult create(CreateOrderCommand command);
  /**
   * OrderStatus.PREPARE 상태만 주문을 취소할 수 있음.
   * 그 이외의 완료되지 않은 상태(SHIPPING, PAID)는 refund 메서드만 접근 가능
   * */
  CancelOrderResponse cancel(CancelOrderRequest request);
  PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request);
  UpdateOrderResponse update(UpdateOrderRequest request);
  @Deprecated
  RefundOrderResponse refund(RefundOrderRequest request);
  RefundOrderResponse refundSync(RefundOrderRequest request);
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
}
