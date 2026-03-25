package com.memecommerce.file.port.usecase.result;

import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PresignResult {
  private final String url;
  private final String key;
  private final Map<String, String> headers;
  public static PresignResult of(String url, String key, Map<String, String> headers){
    return PresignResult.builder()
        .url(url)
        .key(key)
        .headers(headers)
        .build();
  }

  public static PresignResult batch(List<PresignResult> items){
    return null;
  }
}
