package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchProductResponse {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final String ownerNickname;
  private final Instant createdAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long availableQty;
  private final long totalQty;

  public static PatchProductResponse from(Product updated, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(updated.getId())
        .name(updated.getName())
        .description(updated.getDescription())
        .price(updated.getPrice())
        .categories(updated.getCategories())
        .ownerNickname(updated.getOwnerNickname())
        .createdAt(updated.getCreatedAt())
        .imageKeyList(updated.getImageKeyList())
        .certificatesToString(updated.getCertificateKeyList())
        .imageListToString(updated.getImageKeyList())
        .coverImageKey(updated.getCoverImageKey())
        .certVisibility(updated.isCertVisibility())
        .availableQty(availableQty)
        .totalQty(totalQty)
        .build();
  }

  public static PatchProductResponse from(UpdateTxnResult updated, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(updated.getId())
        .name(updated.getName())
        .description(updated.getDescription())
        .price(updated.getPrice())
        .categories(updated.getCategories())
        .ownerNickname(updated.getOwnerNickname())
        .createdAt(updated.getCreatedAt())
        .imageKeyList(updated.getImageKeyList())
        .certificatesToString(updated.getCertificateKeyList())
        .imageListToString(updated.getImageKeyList())
        .coverImageKey(updated.getCoverImageKey())
        .certVisibility(updated.isCertVisibility())
        .availableQty(availableQty)
        .totalQty(totalQty)
        .build();
  }
}
