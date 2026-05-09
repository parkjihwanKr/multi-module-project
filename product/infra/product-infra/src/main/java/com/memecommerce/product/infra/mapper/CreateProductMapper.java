package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateProductMapper extends ProductItemMapper {
  private CreateProductMapper() {}

  public static Map<String, AttributeValue> toItem(Product product) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(ProductDdbConstants.FIELD_ID, stringAttr(product.getId()));
    item.put(ProductDdbConstants.FIELD_USER_SUB, stringAttr(product.getUserSub()));
    item.put(ProductDdbConstants.FIELD_NAME, stringAttr(product.getName()));
    item.put(
        ProductDdbConstants.FIELD_DESCRIPTION,
        product.getDescription() == null ? nullAttr() : stringAttr(product.getDescription()));
    item.put(ProductDdbConstants.FIELD_PRICE, decimalAttr(product.getPrice()));
    item.put(
        ProductDdbConstants.FIELD_CATEGORIES,
        product.getCategories() == null ? nullAttr() : stringAttr(product.getCategories().getCode()));
    item.put(ProductDdbConstants.FIELD_STATUS, stringAttr(product.getStatus().getCode()));
    item.put(
        ProductDdbConstants.FIELD_CREATED_AT,
        instantEpochMillisAttr(product.getCreatedAt()));
    item.put(
        ProductDdbConstants.FIELD_UPDATED_AT,
        instantEpochMillisAttr(product.getUpdatedAt()));
    item.put(
        ProductDdbConstants.FIELD_SALE_START_AT,
        product.getSaleStartAt() == null
            ? nullAttr()
            : instantEpochMillisAttr(product.getSaleStartAt()));
    item.put(
        ProductDdbConstants.FIELD_SALE_END_AT,
        product.getSaleEndAt() == null
            ? nullAttr()
            : instantEpochMillisAttr(product.getSaleEndAt()));
    item.put(
        ProductDdbConstants.FIELD_CERT_VISIBILITY,
        boolAttr(product.isCertVisibility()));
    item.put(
        ProductDdbConstants.FIELD_COVER_IMAGE_KEY,
        product.getCoverImageKey() == null ? nullAttr() : stringAttr(product.getCoverImageKey()));
    item.put(
        ProductDdbConstants.FIELD_IMAGE_KEY_LIST,
        stringListAttr(product.getImageKeyList()));
    item.put(
        ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST,
        stringListAttr(product.getCertificateKeyList()));
    item.put(
        ProductDdbConstants.FIELD_STATUS_CREATED_AT,
        product.getStatusCreatedAt() == null ? nullAttr() : stringAttr(product.getStatusCreatedAt()));
    item.put(
        ProductDdbConstants.FIELD_PREVIOUS_STATUS,
        product.getPreviousStatus() == null
            ? nullAttr()
            : stringAttr(product.getPreviousStatus().getCode()));
    item.put(
        ProductDdbConstants.FIELD_VER,
        product.getVer() == null ? nullAttr() : numberAttr(product.getVer()));
    item.put(
        ProductDdbConstants.FIELD_OWNER_NICKNAME,
        product.getOwnerNickname() == null ? nullAttr() : stringAttr(product.getOwnerNickname()));
    return item;
  }
}
