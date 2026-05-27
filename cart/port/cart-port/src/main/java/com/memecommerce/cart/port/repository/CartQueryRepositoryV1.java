package com.memecommerce.cart.port.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.common.pagination.PageResult;

public interface CartQueryRepositoryV1 {

  PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query);
}
