package com.memecommerce.product.port.usecase.response;

public class ProductResponseSupport {
  private ProductResponseSupport (){}

  public static long defaultViewCount(Long viewCount) {
    return viewCount == null ? 0L : viewCount;
  }
}
