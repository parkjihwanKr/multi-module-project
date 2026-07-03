package com.memecommerce.cart.infra.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.repository.CartQueryRepositoryImplV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartQueryServiceImplV1 implements CartQueryServiceV1 {
  private final CartQueryRepositoryImplV1 queryRepository;

  @Override
  public Cart getById(String id) {
    return queryRepository.findById(id).orElseThrow(
        () -> new CartCustomException(CartExceptionCode.NOT_FOUND));
  }

  @Override
  public int getMyCartTotalCount(String sub) {
    return queryRepository.getMyCartTotalCount(sub);
  }

  @Override
  public PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query) {
    return queryRepository.getSummaryPage(query);
  }

  @Override
  public List<Cart> getAll(GetCartQuery query) {
    return queryRepository.findAll(query);
  }
}
