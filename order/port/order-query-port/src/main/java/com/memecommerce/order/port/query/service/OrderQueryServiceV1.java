package com.memecommerce.order.port.query.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.query.usecase.GetMyOrderPageQuery;
import com.memecommerce.order.port.query.usecase.GetMyProductOrderPageQuery;

public interface OrderQueryServiceV1 {
  Order getById(String id);

  PageResult<Order> getMyItemSummaryPage(GetMyProductOrderPageQuery query);

  PageResult<Order> getMyOrderPage(GetMyOrderPageQuery query);
}
