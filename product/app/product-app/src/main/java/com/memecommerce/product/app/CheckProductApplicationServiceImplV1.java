package com.memecommerce.product.app;

import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CheckProductApplicationServiceImplV1 implements CheckProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;

  @Override
  public void checkDuplicateName(String name) {
    queryService.assertNameNotDuplicated(name);
  }
}
