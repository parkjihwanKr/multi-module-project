package com.memecommerce.product.api.domain.entity;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;

@Getter
@Builder(toBuilder = true)
@DynamoDbBean
@DynamoDbImmutable(builder = Product.ProductBuilder.class)
public final class Product {

  private String id;                  // PK
  private String userSub;             // SK

  private String name;                // GSI : 상품명
  private String description;         // 상품 설명
  private Long price;                 // GSI : 상품 가격
  private Long quantity;              // 상품 수량
  private String status;              // GSI : 상품 상태 - 검수 중, 허용, 차단
  private Instant createdAt;          // GSI : 생성일
  private Instant updatedAt;          // GSI : 수정일
  private boolean certVisibility;     // 상품 증명서 노출 여부
  private List<FileRef> imageList;    // 상품 이미지 리스트
  private List<FileRef> certificates; // 상품 증명서 리스트

  @DynamoDbBean
  @lombok.Value
  @lombok.Builder
  public static class FileRef {
    String filePk;
    String fileSk;
    String type;
  }
}
