package com.memecommerce.file.api.utils;

import com.memecommerce.common.api.utils.KeyHash;

public class ProductKeyUtils {
  private static final String PUBIC_USER_PREFIX = "public/users";
  private static final String PRODUCT_PREFIX = "/products";

  private ProductKeyUtils(){}

  public String makeKey(String pubId){
    return PUBIC_USER_PREFIX+pubId
        +KeyHash.hashId(null, null, 10);
  }
}
