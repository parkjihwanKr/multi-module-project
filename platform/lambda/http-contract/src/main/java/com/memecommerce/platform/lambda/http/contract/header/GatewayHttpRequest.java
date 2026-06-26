package com.memecommerce.platform.lambda.http.contract.header;

import java.util.Map;

public interface GatewayHttpRequest {
  String method();
  Map<String,String> headers();
  String body();                           // null 허용
  Map<String,Object> claims();             // JWT/Authorizer claims (없으면 빈 맵)
  default String claim(String key) {
    Object v = claims().get(key);
    return v == null ? null : String.valueOf(v);
  }
}
