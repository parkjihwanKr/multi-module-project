package com.memecommerce.common.http;

import java.util.Map;

public record HttpResponse(int status, Map<String,String> headers, String body) {
  public static HttpResponse json(int status, Map<String,String> headers, String json) {
    return new HttpResponse(status, headers, (json == null ? "" : json));
  }
}
