package com.memecommerce.product.app.id;

import java.util.UUID;

public class ProductIdGenerator {

  public String generate() {
    return UUID.randomUUID().toString();
  }
}