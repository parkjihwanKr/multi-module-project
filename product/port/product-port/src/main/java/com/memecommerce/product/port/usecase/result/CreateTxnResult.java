package com.memecommerce.product.port.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateTxnResult {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;

  private final String ownerNickname;
  private final String coverImageKey;      // 대표 이미지 설정
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final Instant createdAt;
  private final Long availQty;
  private final Long reservedQty;
  private final Long totalQty;

  public static CreateTxnResult of(
      String id, String name, String description, BigDecimal price,
      String ownerNickname, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, Instant createdAt,
      Long availQty, Long reservedQty, Long totalQty){
    return CreateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .createdAt(createdAt)
        .availQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .build();
  }

  public static CreateTxnResult of(
      String id, String name, String description,
      String ownerNickname, String coverImageKey,
      List<String> imageKeyList, Instant createdAt,
      Long availQty, Long reservedQty, Long totalQty){
    return CreateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .createdAt(createdAt)
        .availQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .build();
  }
}
