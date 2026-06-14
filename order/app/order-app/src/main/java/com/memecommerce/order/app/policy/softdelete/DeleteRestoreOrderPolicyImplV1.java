package com.memecommerce.order.app.policy.softdelete;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

/** ??젣/蹂듦뎄 ?붿껌??寃利앺븯怨?湲곕? ?곹깭瑜?怨꾩궛?쒕떎. */
public class DeleteRestoreOrderPolicyImplV1 implements DeleteRestoreOrderPolicyV1 {

  @Override
  public DeleteRestoreOrderPlan plan(DeleteRestoreOrderRequest request, Order order) {
    // 1) orderId ?쇱튂 寃利?
    if (!request.getId().equals(order.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);

    // 2) 二쇰Ц??sub? 二쇰Ц ??젣/?ы솢?깊솕瑜??붿껌??濡쒓렇??sub媛 ?쇱튂 寃利?
    if (!request.getSub().equals(order.getOrderedSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    // 3) 二쇰Ц ?곹깭媛 ??젣/?ы솢?깊솕瑜??????덈뒗 ?곹깭 寃利?
    if (!OrderStatus.isDeletedStatus(order.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.UNCOMPLETED_STATUS);

    // 4) ?붿껌???곹깭媛 媛숈?吏 寃利?ex) softDelete request -> order.isDeleted == true ? -> ?ㅽ뙣
    if (request.isFlag() == order.getIsDeleted())
      throw new OrderCustomException(OrderExceptionCode.ALREADY_DELETE_OR_RESTORE);

    return DeleteRestoreOrderPlan.of(order.getId(), request.isFlag(), order.getVer());
  }
}
