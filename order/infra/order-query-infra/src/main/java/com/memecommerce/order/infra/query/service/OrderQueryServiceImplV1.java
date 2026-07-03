package com.memecommerce.order.infra.query.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.query.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.query.usecase.GetMyOrderPageQuery;
import com.memecommerce.order.port.query.usecase.GetMyProductOrderPageQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryServiceImplV1 implements OrderQueryServiceV1 {

  private final OrderQueryRepositoryV1 orderQueryRepository;

  @Override
  public Order getById(String id) {
    return orderQueryRepository.findById(id).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<Order> getMyItemSummaryPage(GetMyProductOrderPageQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    PageRequest normalizedPageRequest =
        PageRequest.of(pageRequest.clampSizeMax100(1), pageRequest.getCursor());

    return orderQueryRepository.findMyProductOrderPage(
        query.getItemOwnerSub(),
        query.getStatus(),
        query.getOrderTypes(),
        normalizedPageRequest);
  }

  @Override
  public PageResult<Order> getMyOrderPage(GetMyOrderPageQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    PageRequest normalizedPageRequest =
        PageRequest.of(pageRequest.clampSizeMax100(1), pageRequest.getCursor());

    return orderQueryRepository.findMyOrderPage(
        query.getOrderedSub(), query.getStatus(), query.getOrderTypes(), normalizedPageRequest);
  }
}
