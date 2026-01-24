package com.memecommerce.product.port.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateProductResult {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private String ownerNickname;
  private Instant createdAt;
  private List<String> certificatesToString;
  private List<String> imageListToString;
  private String coverImageKey;
  private List<String> imageKeyList;
  // Not Null
  private boolean certVisibility;
  private long availableQty;

  public static UpdateProductResult from(UpdateTxnResult productTxnResult){
    return UpdateProductResult.builder()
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
        .availableQty(productTxnResult.getQuantity())
        .build();
  }
}
