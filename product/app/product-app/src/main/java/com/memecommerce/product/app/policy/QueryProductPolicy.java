package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import java.util.Map;

public interface QueryProductPolicy {
  boolean isOwner(Product product, String sub);
  void validateGetProductsPage(Map<String, String> query, String sub);
  void validateDuplicateName(String name);
}
