package com.memecommerce.product.infra.crud.validator;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.port.crud.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ProductCrudValidator {
  public void validateCreateTxn(CreateTxnCommand command, String id, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbSchema.FIELD_ID, id);
    requireNonBlank(ProductDdbSchema.FIELD_USER_SUB, command.getUserSub());
    requireNonBlank(ProductDdbSchema.FIELD_OWNER_NICKNAME, command.getOwnerNickname());
    requireNonBlank(ProductDdbSchema.FIELD_NAME, command.getName());
    requireNonNull(ProductDdbSchema.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbSchema.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbSchema.FIELD_TOTAL_QTY, command.getQuantity());
    requireNonNull(ProductDdbSchema.FIELD_CREATED_AT, now);
    requireNoBlankElements(ProductDdbSchema.FIELD_IMAGE_KEY_LIST, command.getImageKeyList());
    requireNoBlankElements(
        ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST, command.getCertificateKeyList());
    requireNoNullElements(ProductDdbSchema.FIELD_TAGS, command.getTags());
    requireCoverImage(command.getCoverImageKey(), command.getImageKeyList());
  }

  public void validateUpdateTxn(PatchTxnCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbSchema.FIELD_ID, command.getId());
    requireNonBlank(ProductDdbSchema.FIELD_USER_SUB, command.getUserSub());
    requireNonBlank(ProductDdbSchema.FIELD_OWNER_NICKNAME, command.getOwnerNickname());
    requireNonBlank(ProductDdbSchema.FIELD_NAME, command.getName());
    requireNonNull(ProductDdbSchema.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbSchema.FIELD_PRICE, command.getPrice());
    requireNonBlank(ProductDdbSchema.FIELD_STATUS, command.getStatus().getCode());
    requireNonNull(ProductDdbSchema.FIELD_UPDATED_AT, now);
    requireNonNull(ProductDdbSchema.FIELD_CREATED_AT, command.getCreatedAt());
    requirePositiveIfPresent(ProductDdbSchema.FIELD_TOTAL_QTY, command.getQuantity());
    requireNoBlankElements(ProductDdbSchema.FIELD_IMAGE_KEY_LIST, command.getImageKeyList());
    requireNoBlankElements(
        ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST, command.getCertificateKeyList());
    requireNoNullElements(ProductDdbSchema.FIELD_TAGS, command.getTags());
    requireCoverImage(command.getCoverImageKey(), command.getImageKeyList());
  }

  public void validatePatchTags(PatchProductTagsTxnCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbSchema.FIELD_ID, command.getId());
    requireNonNull(ProductDdbSchema.FIELD_UPDATED_AT, now);
    requireNonNull(ProductDdbSchema.FIELD_TAGS, command.getProductTags());
    if (command.getProductTags().isEmpty()) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT, ProductDdbSchema.FIELD_TAGS);
    }
    requireNoNullElements(ProductDdbSchema.FIELD_TAGS, command.getProductTags());
  }

  public void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0L) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requirePositiveIfPresent(String fieldName, Long value) {
    if (value != null && value <= 0L) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requirePositive(String fieldName, BigDecimal value) {
    if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requireNonNegativeIfPresent(String fieldName, Long value) {
    if (value != null && value < 0L) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requireNoBlankElements(String fieldName, List<String> values) {
    if (values == null || values.isEmpty()) {
      return;
    }
    for (String value : values) {
      if (value == null || value.isBlank()) {
        throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
      }
    }
  }

  public void requireNoNullElements(String fieldName, List<?> values) {
    if (values == null || values.isEmpty()) {
      return;
    }
    for (Object value : values) {
      if (value == null) {
        throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, fieldName);
      }
    }
  }

  public void requireCoverImage(String coverImageKey, List<String> imageKeyList) {
    if (imageKeyList == null || imageKeyList.isEmpty()) {
      return;
    }
    requireNonBlank(ProductDdbSchema.FIELD_COVER_IMAGE_KEY, coverImageKey);
    if (!imageKeyList.contains(coverImageKey)) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT, ProductDdbSchema.FIELD_COVER_IMAGE_KEY);
    }
  }

  public void requireValidSalePeriod(Instant saleStartAt, Instant saleEndAt) {
    if (saleStartAt == null || saleEndAt == null) {
      return;
    }
    if (!saleStartAt.isBefore(saleEndAt)) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          ProductDdbSchema.FIELD_SALE_START_AT
              + "은 "
              + ProductDdbSchema.FIELD_SALE_END_AT
              + "보다 이전이어야 합니다.");
    }
  }
}
