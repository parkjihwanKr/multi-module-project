package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.FileMeta;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ProductRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDto {
    private String name;                  // 상품명
    private String description;           // 상품 설명
    private Long quantity;                // 수량
    private Long price;                   // 원화만 가능
    private List<FileMeta> images;        // 상품 이미지
    private List<FileMeta> certificates;  // 상품 증명 파일

    private String coverImageKey;
    private List<String> imageKeyList;
    private List<String> certificateKeyList;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class GetListDto {
    private int page;
    private int size;
    private Boolean mine;
  }
}
