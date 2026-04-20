package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateProductDraftResponse {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final String ownerNickname;
  private final Instant createdAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  // Not Null
  private final boolean certVisibility;
  private final long availableQty;
  private final long reservedQty;
  private final long totalQty;
  private final String message;

  public static CreateProductDraftResponse from(
      Product product, Long availQty, Long reservedQty, Long totalQty){
    return CreateProductDraftResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .certificatesToString(product.getCertificateKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .availableQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .message("상품 초안 검토 후, 상품이 등록됩니다.")
        .build();
  }
}
