package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PatchProductItemMapper extends ProductItemMapper {

  private PatchProductItemMapper() {
  }

  public static String updateExpression() {
    return ProductDdbExpressions.updateSetProductFields();
  }

  public static String ownerConditionExpression() {
    return ProductDdbExpressions.conditionExistsIdAndMatchUserSub();
  }

  public static Map<String, String> updateAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_USER_SUB,
        ProductDdbSchema.FIELD_NAME,
        ProductDdbSchema.FIELD_DESCRIPTION,
        ProductDdbSchema.FIELD_PRICE,
        ProductDdbSchema.FIELD_CATEGORIES,
        ProductDdbSchema.FIELD_TAGS,
        ProductDdbSchema.FIELD_SEARCHABLE,
        ProductDdbSchema.FIELD_SEARCH_BOOST_SCORE,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_COVER_IMAGE_KEY,
        ProductDdbSchema.FIELD_IMAGE_KEY_LIST,
        ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST,
        ProductDdbSchema.FIELD_CERT_VISIBILITY,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT
    );
  }

  public static Map<String, AttributeValue> updateAttributeValues(
      UpdateProductCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(ProductDdbExpressions.valueUserSub(), stringAttr(command.getUserSub())),
        Map.entry(ProductDdbExpressions.valueName(), stringAttr(command.getName())),
        Map.entry(
            ProductDdbExpressions.valueDescription(),
            command.getDescription() == null
                ? nullAttr()
                : stringAttr(command.getDescription())),
        Map.entry(ProductDdbExpressions.valuePrice(), decimalAttr(command.getPrice())),
        Map.entry(
            ProductDdbExpressions.valueCategories(),
            command.getCategories() == null
                ? nullAttr()
                : stringAttr(command.getCategories().getCode())),
        Map.entry(
            ProductDdbExpressions.valueTags(),
            productTagListAttr(command.getTags())),
        Map.entry(
            ProductDdbExpressions.valueSearchable(),
            boolAttr(command.isSearchable())),
        Map.entry(
            ProductDdbExpressions.valueSearchBoostScore(),
            command.getSearchBoostScore() == null
                ? nullAttr()
                : numberAttr(command.getSearchBoostScore())),
        Map.entry(
            ProductDdbExpressions.valueStatus(),
            stringAttr(ProductStatus.REVIEW_PENDING.getCode())),
        Map.entry(
            ProductDdbExpressions.valueCoverImageKey(),
            command.getCoverImageKey() == null
                ? nullAttr()
                : stringAttr(command.getCoverImageKey())),
        Map.entry(
            ProductDdbExpressions.valueImageKeyList(),
            stringListAttr(command.getImageKeyList())),
        Map.entry(
            ProductDdbExpressions.valueCertificateKeyList(),
            stringListAttr(command.getCertificateKeyList())),
        Map.entry(
            ProductDdbExpressions.valueCertVisibility(),
            boolAttr(command.getCertVisibility())),
        Map.entry(
            ProductDdbExpressions.valueUpdatedAt(),
            instantEpochMillisAttr(now)),
        Map.entry(
            ProductDdbExpressions.valueStatusCreatedAt(),
            stringAttr(statusCreatedAt(ProductStatus.REVIEW_PENDING, now)))
    );
  }

  public static String getStatusCreatedAt(ProductStatus status, Instant now) {
    return statusCreatedAt(status, now);
  }

  private static AttributeValue productTagListAttr(java.util.List<com.memecommerce.product.domain.entity.ProductTag> tags) {
    java.util.List<AttributeValue> values = new java.util.ArrayList<>();
    if (tags != null) {
      for (com.memecommerce.product.domain.entity.ProductTag tag : tags) {
        if (tag != null) {
          values.add(stringAttr(tag.getCode()));
        }
      }
    }
    return AttributeValue.builder().l(values).build();
  }

  private static String statusCreatedAt(ProductStatus status, Instant now) {
    return status.getCode() + "#" + now.toEpochMilli();
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }

  private static String tokenOf(String field) {
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (Objects.equals(entry.getValue(), field)) {
        return entry.getKey();
      }
    }
    throw new IllegalArgumentException("Unsupported product field: " + field);
  }
}