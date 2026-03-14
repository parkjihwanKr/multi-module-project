package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.query.CreateProductQuery;
import com.memecommerce.product.port.usecase.query.UpdateProductQuery;

public interface ProductQueryServiceV1 {
  Product create(CreateProductQuery query);
  Product update(UpdateProductQuery query);
}
