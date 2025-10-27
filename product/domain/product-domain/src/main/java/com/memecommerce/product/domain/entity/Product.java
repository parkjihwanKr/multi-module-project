package com.memecommerce.product.domain.entity;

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

  private String id;      // PK
  private String userSub; // SK
  private String name;    // 상품명
  private Long quantity;  // 상품 수량

  private List<FileRef> certificates;

  @DynamoDbBean
  @lombok.Value
  @lombok.Builder
  public static class FileRef {
    String filePk;
    String fileSk;
  }
}
