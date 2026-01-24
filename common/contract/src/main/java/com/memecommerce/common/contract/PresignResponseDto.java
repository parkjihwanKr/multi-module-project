package com.memecommerce.common.contract;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PresignResponseDto {
  private String url;
  private String key;
  private Map<String, String> headers;
}
