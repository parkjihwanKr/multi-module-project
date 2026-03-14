package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ProductAtomicRepositoryImplV1 implements ProductAtomicRepositoryV1 {
  private final String productTable;
  private final DynamoDbClient dynamoDbClient;

  public ProductAtomicRepositoryImplV1(String productTable, DynamoDbClient dynamoDbClient){
    if (productTable == null || productTable.isEmpty())
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_TABLE);
    this.productTable = productTable;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public Product updateSoldOut(String id) {
    // 1) productId 검증
    if (id == null || id.isEmpty())
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    // 2) product status 변경
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(productTable)
        .key(pk(id))
        .updateExpression("SET #status = :status")
        .conditionExpression("attribute_exists(id)")
        .expressionAttributeNames(Map.of("#status", "status"))
        .expressionAttributeValues(
            Map.of(":status", AttributeValue.fromS(ProductStatus.SOLD_OUT.getCode())))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return mapToProduct(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }
  }

  private Map<String, AttributeValue> pk(String id) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put("id", AttributeValue.fromS(id));
    return key;
  }

  private Product mapToProduct(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty())
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    // PK (Product 엔티티는 DynamoDB PK가 "id")
    String id = getS(attrs, "id");
    if (id == null || id.isBlank())
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    // required-ish fields (도메인 정책에 따라 완화 가능)
    String userSub = getS(attrs, "userSub");
    String name = getS(attrs, "name");

    String description = getS(attrs, "description");
    BigDecimal price = getBigDecimal(attrs, "price");

    // status: ProductStatus(code) -> enum
    String statusCode = getS(attrs, "status");
    ProductStatus status = (statusCode == null || statusCode.isBlank())
        ? null
        : ProductStatus.from(statusCode); // 프로젝트에 맞게 fromCode / ofCode 등으로 조정

    Instant createdAt = getInstantEpochMillis(attrs, "createdAt");
    Instant updatedAt = getInstantEpochMillis(attrs, "updatedAt");

    boolean certVisibility = getBool(attrs, "certVisibility", false);

    String coverImageKey = getS(attrs, "coverImageKey");
    List<String> imageKeyList = getStringList(attrs, "imageKeyList");
    List<String> certificateKeyList = getStringList(attrs, "certificateKeyList");

    String statusCreatedAt = getS(attrs, "statusCreatedAt");
    Long ver = getNLong(attrs, "ver");

    String ownerNickname = getS(attrs, "ownerNickname");

    return Product.Builder.builder()
        .id(id)
        .userSub(userSub)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .certVisibility(certVisibility)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .statusCreatedAt(statusCreatedAt)
        .ver(ver)
        .ownerNickname(ownerNickname)
        .build();
  }

  private static String getS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String s = v.s();
    return (s == null || s.isBlank()) ? null : s;
  }

  private static Long getNLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null || v.n() == null || v.n().isBlank()) return null;
    try {
      return Long.parseLong(v.n());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static BigDecimal getBigDecimal(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null || v.n() == null || v.n().isBlank()) return null;
    try {
      return new BigDecimal(v.n());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static boolean getBool(Map<String, AttributeValue> attrs, String key, boolean defaultValue) {
    AttributeValue v = attrs.get(key);
    if (v == null) return defaultValue;
    // AWS SDK v2: bool() 사용 가능 (없으면 nul -> default)
    Boolean b = v.bool();
    return (b == null) ? defaultValue : b;
  }

  private static Instant getInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long epochMillis = getNLong(attrs, key);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  private static List<String> getStringList(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null || v.l() == null) return null;

    List<AttributeValue> list = v.l();
    if (list.isEmpty()) return List.of();

    List<String> out = new ArrayList<>(list.size());
    for (AttributeValue av : list) {
      if (av == null) continue;
      String s = av.s();
      if (s != null) out.add(s);
    }
    return out;
  }

}
