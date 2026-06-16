package com.memecommerce.cart.port.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;

public interface CartQueryServiceV1 {
  Cart getById(String id);
  int getMyCartTotalCount(String sub);
  PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query);
  List<Cart> getAll(GetCartQuery query);
}
