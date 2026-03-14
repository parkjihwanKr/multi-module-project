package com.memecommerce.product.infra.export;

import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandOutboundPortImplV1 implements ProductCommandOutboundPortV1 {

  private final ProductTxnRepositoryV1 productTxnRepository;
}
