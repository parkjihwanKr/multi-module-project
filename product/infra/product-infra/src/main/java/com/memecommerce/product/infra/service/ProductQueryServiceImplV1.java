package com.memecommerce.product.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductQueryServiceImplV1 implements ProductQueryServiceV1 {

  private final ProductQueryRepositoryV1 productQueryRepository;

  @Override
  public void assertNameNotDuplicated(String name) {
    productQueryRepository.assertNameNotDuplicated(name);
  }

  @Override
  public Product getById(String id) {
    return productQueryRepository.findById(id).orElseThrow(
        ()-> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<GetProductSummaryResult> getSummaryPage(GetProductSummaryPageQuery query) {
    return productQueryRepository.getSummaryPage(query);
  }

  @Override
  public Product existAndValidById(String productId, String ownerSub) {
    Product product = getById(productId);
    if (product.getUserSub().equals(ownerSub)) return product;
    throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
  }
}
