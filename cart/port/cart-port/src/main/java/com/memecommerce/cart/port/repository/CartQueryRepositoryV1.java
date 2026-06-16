package com.memecommerce.cart.port.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;
import java.util.Optional;

public interface CartQueryRepositoryV1 {
  Optional<Cart> findById(String id);
  int getMyCartTotalCount(String sub);
  PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query);
  List<Cart> findAll(GetCartQuery query);
}
