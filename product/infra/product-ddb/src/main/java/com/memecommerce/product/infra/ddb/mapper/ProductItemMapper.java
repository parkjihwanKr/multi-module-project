package com.memecommerce.product.infra.ddb.mapper;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class ProductItemMapper {
  protected ProductItemMapper() {}

  public static AttributeValue stringAttr(String value) {
    return AttributeValue.builder().s(value).build();
  }

  public static AttributeValue numberAttr(Number value) {
    return AttributeValue.builder().n(String.valueOf(value)).build();
  }

  public static AttributeValue decimalAttr(BigDecimal value) {
    return AttributeValue.builder().n(value.toPlainString()).build();
  }

  public static AttributeValue boolAttr(Boolean value) {
    return AttributeValue.builder().bool(Boolean.TRUE.equals(value)).build();
  }

  public static AttributeValue instantEpochMillisAttr(Instant value) {
    return AttributeValue.builder().n(Long.toString(value.toEpochMilli())).build();
  }

  public static AttributeValue nullAttr() {
    return AttributeValue.builder().nul(true).build();
  }

  public static AttributeValue stringListAttr(List<String> values) {
    List<AttributeValue> list = new ArrayList<>();
    if (values != null) {
      for (String value : values) {
        if (value == null) {
          continue;
        }
        list.add(stringAttr(value));
      }
    }
    return AttributeValue.builder().l(list).build();
  }

  public static Product toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, ProductDdbSchema.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }

    return Product.builder()
        .id(id)
        .inventoryIds(stringListValue(attrs, ProductDdbSchema.FIELD_INVENTORY_IDS))
        .userSub(stringValue(attrs, ProductDdbSchema.FIELD_USER_SUB))
        .name(stringValue(attrs, ProductDdbSchema.FIELD_NAME))
        .description(stringValue(attrs, ProductDdbSchema.FIELD_DESCRIPTION))
        .price(decimalValue(attrs, ProductDdbSchema.FIELD_PRICE))
        .categories(categoryValue(attrs, ProductDdbSchema.FIELD_CATEGORIES))
        .color(colorValue(attrs, ProductDdbSchema.FIELD_COLOR))
        .size(sizeValue(attrs, ProductDdbSchema.FIELD_SIZE))
        .tags(productTagListValue(attrs, ProductDdbSchema.FIELD_TAGS))
        .status(statusValue(attrs, ProductDdbSchema.FIELD_STATUS))
        .createdAt(instantEpochMillisValue(attrs, ProductDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, ProductDdbSchema.FIELD_UPDATED_AT))
        .saleStartAt(instantEpochMillisValue(attrs, ProductDdbSchema.FIELD_SALE_START_AT))
        .saleEndAt(instantEpochMillisValue(attrs, ProductDdbSchema.FIELD_SALE_END_AT))
        .certVisibility(boolValue(attrs, ProductDdbSchema.FIELD_CERT_VISIBILITY, false))
        .coverImageKey(stringValue(attrs, ProductDdbSchema.FIELD_COVER_IMAGE_KEY))
        .thumbnailProductImageKey(
            stringValue(attrs, ProductDdbSchema.FIELD_THUMBNAIL_PRODUCT_IMAGE_KEY))
        .imageKeyList(stringListValue(attrs, ProductDdbSchema.FIELD_IMAGE_KEY_LIST))
        .certificateKeyList(stringListValue(attrs, ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST))
        .statusCreatedAt(stringValue(attrs, ProductDdbSchema.FIELD_STATUS_CREATED_AT))
        .previousStatus(statusValue(attrs, ProductDdbSchema.FIELD_PREVIOUS_STATUS))
        .ver(longValue(attrs, ProductDdbSchema.FIELD_VER))
        .ownerNickname(stringValue(attrs, ProductDdbSchema.FIELD_OWNER_NICKNAME))
        .build();
  }

  public static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return (value == null || value.isBlank()) ? null : value;
  }

  protected static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  protected static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  protected static boolean boolValue(
      Map<String, AttributeValue> item, String fieldName, boolean defaultValue) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.bool() == null) {
      return defaultValue;
    }
    return attributeValue.bool();
  }

  protected static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  protected static ProductStatus statusValue(Map<String, AttributeValue> item, String fieldName) {
    String statusCode = stringValue(item, fieldName);
    return statusCode == null ? null : ProductStatus.from(statusCode);
  }

  protected static ProductCategory categoryValue(
      Map<String, AttributeValue> item, String fieldName) {
    String categoryCode = stringValue(item, fieldName);
    return categoryCode == null ? null : ProductCategory.from(categoryCode);
  }

  protected static List<ProductColor> colorValue(
      Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || Boolean.TRUE.equals(value.nul())) return List.of();
    // 기존 단일 문자열을 리스트로 읽는다.
    if (value.s() != null) return List.of(ProductColor.from(value.s()));
    return value.l().stream().map(entry -> ProductColor.from(entry.s())).toList();
  }

  protected static List<ProductSize> sizeValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || Boolean.TRUE.equals(value.nul())) return List.of();
    // 기존 단일 문자열을 리스트로 읽는다.
    if (value.s() != null) return List.of(ProductSize.from(value.s()));
    return value.l().stream().map(entry -> ProductSize.from(entry.s())).toList();
  }

  protected static List<String> stringListValue(
      Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.l() == null) {
      return null;
    }

    List<String> values = new ArrayList<>();
    for (AttributeValue entry : attributeValue.l()) {
      if (entry == null || entry.s() == null) {
        continue;
      }
      values.add(entry.s());
    }
    return values;
  }

  protected static List<CatalogTag> productTagListValue(
      Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.l() == null) {
      return List.of();
    }

    List<CatalogTag> values = new ArrayList<>();
    for (AttributeValue entry : attributeValue.l()) {
      if (entry == null || entry.s() == null || entry.s().isBlank()) {
        continue;
      }
      values.add(CatalogTag.fromCode(entry.s()));
    }
    return values;
  }

  public static Instant instantValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null) {
      return null;
    }
    if (value.n() != null && !value.n().isBlank()) {
      return Instant.ofEpochMilli(Long.parseLong(value.n()));
    }
    if (value.s() != null && !value.s().isBlank()) {
      return Instant.parse(value.s());
    }
    return null;
  }
}
