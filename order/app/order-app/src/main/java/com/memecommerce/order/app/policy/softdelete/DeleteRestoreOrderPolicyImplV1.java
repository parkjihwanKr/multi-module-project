package com.memecommerce.order.app.policy.softdelete;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

/** 삭제/복구 요청을 검증하고 기대 상태를 계산한다. */
public class DeleteRestoreOrderPolicyImplV1 implements DeleteRestoreOrderPolicyV1 {

  @Override
  public DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order) {
    // 1) orderId 일치 검증
    if (!request.getId().equals(order.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);

    // 2) 주문한 sub와 주문 삭제/재활성화를 요청한 로그인 sub가 일치 검증
    if (!request.getSub().equals(order.getOrderedSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    // 3) 주문 상태가 삭제/재활성화를 할 수 있는 상태 검증
    if (!OrderStatus.isDeletedStatus(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.UNCOMPLETED_STATUS);

    // 4) 요청한 상태가 같은지 검증 ex) softDelete request -> order.isDeleted == true ? -> 실패
    if (request.isFlag() == order.getIsDeleted())
      throw new OrderCustomException(OrderExceptionCode.ALREADY_DELETE_OR_RESTORE);

    return DeleteRestoreOrderPlan.of(order.getId(), request.isFlag(), order.getVer());
  }
}
