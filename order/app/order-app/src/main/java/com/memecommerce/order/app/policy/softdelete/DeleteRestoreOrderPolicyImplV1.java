package com.memecommerce.order.app.policy.softdelete;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;

/** ??젣/蹂듦뎄 ?붿껌??寃利앺븯怨?湲곕? ?곹깭瑜?怨꾩궛?쒕떎. */
public class DeleteRestoreOrderPolicyImplV1 implements DeleteRestoreOrderPolicyV1 {

  @Override
  public DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order) {
    if (!request.getId().equals(order.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);

    if (!request.getSub().equals(order.getOrderedSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    if (!OrderStatus.isDeletedStatus(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.UNCOMPLETED_STATUS);

    if (request.isFlag() == order.getIsDeleted())
      throw new OrderCustomException(OrderExceptionCode.ALREADY_DELETE_OR_RESTORE);

    return DeleteRestoreOrderPlan.of(order.getId(), request.isFlag(), order.getVer());
  }
}
