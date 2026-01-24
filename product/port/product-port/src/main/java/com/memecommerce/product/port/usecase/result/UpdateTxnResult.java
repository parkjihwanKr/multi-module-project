package com.memecommerce.product.port.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateTxnResult {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final Long quantity;
  private final String ownerNickname;
  private final String coverImageKey;      // 대표 이미지 설정
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final Instant createdAt;

  public static UpdateTxnResult of(
      String id, String name, String description, BigDecimal price, Long quantity,
      String ownerNickname, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, Instant createdAt){
    return UpdateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .quantity(quantity)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .createdAt(createdAt)
        .build();
  }

  public static UpdateTxnResult of(
      String id, String name, String description, Long quantity,
      String ownerNickname, String coverImageKey,
      List<String> imageKeyList, Instant createdAt){
    return UpdateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .quantity(quantity)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .createdAt(createdAt)
        .build();
  }
}
