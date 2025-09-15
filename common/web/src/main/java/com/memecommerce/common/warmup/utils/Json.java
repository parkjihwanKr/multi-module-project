package com.memecommerce.common.warmup.utils;

import com.fasterxml.jackson.databind.ObjectMapper;

public final class Json {
  private static final ObjectMapper objectMapper = new ObjectMapper();
  private Json(){}
  public static String toJson(Object o) {
    try {
      return objectMapper.writeValueAsString(o);
    } catch (Exception e) {
      return "{}";
    }
  }
}
