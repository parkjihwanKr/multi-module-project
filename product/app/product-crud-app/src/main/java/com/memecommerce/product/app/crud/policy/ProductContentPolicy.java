package com.memecommerce.product.app.crud.policy;

public interface ProductContentPolicy {
  void validate(String name, String description);

  void validateName(String name);

  void validateDescription(String description);
}
