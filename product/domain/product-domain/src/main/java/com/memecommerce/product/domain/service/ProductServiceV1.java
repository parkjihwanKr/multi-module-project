package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductResponseView;
import com.memecommerce.product.domain.entity.ProductView;
import java.util.List;

public interface ProductServiceV1 {
  ProductResponseView create(
      ProductView productView, String userSub, List<FileRef> fileRefs);
}
