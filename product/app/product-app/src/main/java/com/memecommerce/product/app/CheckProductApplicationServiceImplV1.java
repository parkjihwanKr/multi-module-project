package com.memecommerce.product.app;

import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CheckProductApplicationServiceImplV1
    implements CheckProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductPolicies policies;

  @Override
  public void checkDuplicateName(String name) {
    policies.validateCheckDuplicateName(name);
    queryService.assertNameNotDuplicated(name);
  }
}
