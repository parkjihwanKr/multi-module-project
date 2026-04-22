package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PatchProductItemMapper extends ProductItemMapper{
  public static Map<String, String> updateAttributeNames() {
    return Map.ofEntries(
        Map.entry(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID),
        Map.entry(ProductDdbConstants.NAME_USER_SUB, ProductDdbConstants.FIELD_USER_SUB),
        Map.entry(ProductDdbConstants.NAME_NAME, ProductDdbConstants.FIELD_NAME),
        Map.entry(ProductDdbConstants.NAME_DESCRIPTION, ProductDdbConstants.FIELD_DESCRIPTION),
        Map.entry(ProductDdbConstants.NAME_PRICE, ProductDdbConstants.FIELD_PRICE),
        Map.entry(ProductDdbConstants.NAME_CATEGORIES, ProductDdbConstants.FIELD_CATEGORIES),
        Map.entry(ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS),
        Map.entry(ProductDdbConstants.NAME_COVER_IMAGE_KEY, ProductDdbConstants.FIELD_COVER_IMAGE_KEY),
        Map.entry(ProductDdbConstants.NAME_IMAGE_KEY_LIST, ProductDdbConstants.FIELD_IMAGE_KEY_LIST),
        Map.entry(ProductDdbConstants.NAME_CERTIFICATE_KEY_LIST, ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST),
        Map.entry(ProductDdbConstants.NAME_CERT_VISIBILITY, ProductDdbConstants.FIELD_CERT_VISIBILITY),
        Map.entry(ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT),
        Map.entry(ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT)
    );
  }

  public static Map<String, AttributeValue> updateAttributeValues(
      UpdateProductCommand command, Instant now) {
    return Map.ofEntries(
        Map.entry(ProductDdbConstants.VALUE_USER_SUB, ProductItemMapper.stringAttr(command.getUserSub())),
        Map.entry(ProductDdbConstants.VALUE_NAME, ProductItemMapper.stringAttr(command.getName())),
        Map.entry(
            ProductDdbConstants.VALUE_DESCRIPTION,
            command.getDescription() == null
                ? ProductItemMapper.nullAttr()
                : ProductItemMapper.stringAttr(command.getDescription())),
        Map.entry(ProductDdbConstants.VALUE_PRICE, ProductItemMapper.decimalAttr(command.getPrice())),
        Map.entry(
            ProductDdbConstants.VALUE_CATEGORIES,
            command.getCategories() == null
                ? ProductItemMapper.nullAttr()
                : ProductItemMapper.stringAttr(command.getCategories().getCode())),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS,
            ProductItemMapper.stringAttr(ProductStatus.REVIEW_PENDING.getCode())),
        Map.entry(
            ProductDdbConstants.VALUE_COVER_IMAGE_KEY,
            command.getCoverImageKey() == null
                ? ProductItemMapper.nullAttr()
                : ProductItemMapper.stringAttr(command.getCoverImageKey())),
        Map.entry(
            ProductDdbConstants.VALUE_IMAGE_KEY_LIST,
            ProductItemMapper.stringListAttr(command.getImageKeyList())),
        Map.entry(
            ProductDdbConstants.VALUE_CERTIFICATE_KEY_LIST,
            ProductItemMapper.stringListAttr(command.getCertificateKeyList())),
        Map.entry(
            ProductDdbConstants.VALUE_CERT_VISIBILITY,
            ProductItemMapper.boolAttr(command.getCertVisibility())),
        Map.entry(
            ProductDdbConstants.VALUE_UPDATED_AT,
            ProductItemMapper.instantEpochMillisAttr(now)),
        Map.entry(
            ProductDdbConstants.VALUE_STATUS_CREATED_AT,
            ProductItemMapper.stringAttr(statusCreatedAt(ProductStatus.REVIEW_PENDING, now))));
  }

  private static String statusCreatedAt(ProductStatus status, Instant now) {
    return status.getCode() + "#" + now.toEpochMilli();
  }

  public static String getStatusCreatedAt(ProductStatus status, Instant now){
    return statusCreatedAt(status, now);
  }
}
