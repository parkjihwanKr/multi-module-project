package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderMyProductOrderPageApplicationServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderMyProductOrderPageApplicationServiceImplV1
    implements OrderMyProductOrderPageApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderServiceV1 orderService;

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request) {
    userOutboundPort.validateSellerOrThrow(request.getSub());

    PageResult<Order> myProductOrderPageResult =
        orderService.getMyProductOrderPage(
            request.getSub(), request.getStatus(), request.getPageRequest());

    return myProductOrderPageResult.mapItems(GetMyProductOrderResult::toGetMyProductOrderResult);
  }
}
