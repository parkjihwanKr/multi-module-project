package com.memecommerce.common.pagination;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PageRequest {
  int size;
  String cursor;  // BASE64

  public int clampSize(int min, int max){
    int s = size <= 0 ? min : size;
    return Math.max(min, Math.min(s, max));
  }
}
