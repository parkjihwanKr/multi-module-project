package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateProductMapper extends ProductItemMapper {

  private CreateProductMapper() {}

  public static Map<String, AttributeValue> toItem(Product product) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(ProductDdbSchema.FIELD_ID, stringAttr(product.getId()));
    item.put(ProductDdbSchema.FIELD_USER_SUB, stringAttr(product.getUserSub()));
    item.put(ProductDdbSchema.FIELD_NAME, stringAttr(product.getName()));
    item.put(
        ProductDdbSchema.FIELD_DESCRIPTION,
        product.getDescription() == null ? nullAttr() : stringAttr(product.getDescription()));
    item.put(ProductDdbSchema.FIELD_PRICE, decimalAttr(product.getPrice()));
    item.put(
        ProductDdbSchema.FIELD_CATEGORIES,
        product.getCategory() == null ? nullAttr() : stringAttr(product.getCategory().getCode()));
    item.put(
        ProductDdbSchema.FIELD_COLOR,
        product.getColor() == null ? nullAttr() : stringAttr(product.getColor().getCode()));
    item.put(
        ProductDdbSchema.FIELD_SIZE,
        product.getSize() == null ? nullAttr() : stringAttr(product.getSize().getCode()));
    item.put(
        ProductDdbSchema.FIELD_TAGS,
        productTagListAttr(product.getTags()));
    item.put(
        ProductDdbSchema.FIELD_SEARCHABLE,
        boolAttr(product.isSearchable()));
    item.put(
        ProductDdbSchema.FIELD_SEARCH_BOOST_SCORE,
        product.getSearchBoostScore() == null ? nullAttr() : numberAttr(product.getSearchBoostScore()));
    item.put(
        ProductDdbSchema.FIELD_VIEW_COUNT,
        product.getViewCount() == null ? numberAttr(0) : numberAttr(product.getViewCount()));
    item.put(ProductDdbSchema.FIELD_STATUS, stringAttr(product.getStatus().getCode()));
    item.put(
        ProductDdbSchema.FIELD_CREATED_AT,
        instantEpochMillisAttr(product.getCreatedAt()));
    item.put(
        ProductDdbSchema.FIELD_UPDATED_AT,
        instantEpochMillisAttr(product.getUpdatedAt()));
    item.put(
        ProductDdbSchema.FIELD_SALE_START_AT,
        product.getSaleStartAt() == null
            ? nullAttr()
            : instantEpochMillisAttr(product.getSaleStartAt()));
    item.put(
        ProductDdbSchema.FIELD_SALE_END_AT,
        product.getSaleEndAt() == null
            ? nullAttr()
            : instantEpochMillisAttr(product.getSaleEndAt()));
    item.put(
        ProductDdbSchema.FIELD_CERT_VISIBILITY,
        boolAttr(product.isCertVisibility()));
    item.put(
        ProductDdbSchema.FIELD_COVER_IMAGE_KEY,
        product.getCoverImageKey() == null ? nullAttr() : stringAttr(product.getCoverImageKey()));
    item.put(
        ProductDdbSchema.FIELD_IMAGE_KEY_LIST,
        stringListAttr(product.getImageKeyList()));
    item.put(
        ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST,
        stringListAttr(product.getCertificateKeyList()));
    item.put(
        ProductDdbSchema.FIELD_STATUS_CREATED_AT,
        product.getStatusCreatedAt() == null ? nullAttr() : stringAttr(product.getStatusCreatedAt()));
    item.put(
        ProductDdbSchema.FIELD_PREVIOUS_STATUS,
        product.getPreviousStatus() == null
            ? nullAttr()
            : stringAttr(product.getPreviousStatus().getCode()));
    item.put(
        ProductDdbSchema.FIELD_VER,
        product.getVer() == null ? nullAttr() : numberAttr(product.getVer()));
    item.put(
        ProductDdbSchema.FIELD_OWNER_NICKNAME,
        product.getOwnerNickname() == null ? nullAttr() : stringAttr(product.getOwnerNickname()));
    return item;
  }

  private static AttributeValue productTagListAttr(
      java.util.List<com.memecommerce.common.domain.catalog.CatalogTag> tags
  ) {
    java.util.List<AttributeValue> values = new java.util.ArrayList<>();
    if (tags != null) {
      for (com.memecommerce.common.domain.catalog.CatalogTag tag : tags) {
        if (tag != null) {
          values.add(stringAttr(tag.getCode()));
        }
      }
    }
    return AttributeValue.builder().l(values).build();
  }
}
