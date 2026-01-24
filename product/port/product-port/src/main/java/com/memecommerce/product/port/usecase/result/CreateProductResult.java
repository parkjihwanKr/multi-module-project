package com.memecommerce.product.port.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateProductResult {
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

  public static CreateProductResult from(
      CreateTxnResult productTxnResult){
    return CreateProductResult.builder()
        .id(productTxnResult.getId())
        .name(productTxnResult.getName())
        .description(productTxnResult.getDescription())
        .price(productTxnResult.getPrice())
        .ownerNickname(productTxnResult.getOwnerNickname())
        .createdAt(productTxnResult.getCreatedAt())
        .imageKeyList(productTxnResult.getImageKeyList())
        .certificatesToString(productTxnResult.getCertificateKeyList())
        .imageListToString(productTxnResult.getImageKeyList())
        .coverImageKey(productTxnResult.getCoverImageKey())
        .availableQty(productTxnResult.getAvailQty())
        .reservedQty(productTxnResult.getReservedQty())
        .totalQty(productTxnResult.getTotalQty())
        .build();
  }
}
