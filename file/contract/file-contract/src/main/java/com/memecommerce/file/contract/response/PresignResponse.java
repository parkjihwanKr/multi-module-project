package com.memecommerce.file.contract.response;

import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PresignResponse {
  private final String url;
  private final String key;
  private final Map<String, String> headers;
  private final String uploadIntentId;
  private final List<PresignResponse> items;

  public static PresignResponse of(String url, String key, Map<String, String> headers){
    return PresignResponse.builder()
        .url(url)
        .key(key)
        .headers(headers)
        .build();
  }

  public static PresignResponse batch(List<PresignResponse> items){
    return batch(items, null);
  }

  public static PresignResponse batch(List<PresignResponse> items, String uploadIntentId){
    return PresignResponse.builder()
        .items(items)
        .uploadIntentId(uploadIntentId)
        .build();
  }
}
