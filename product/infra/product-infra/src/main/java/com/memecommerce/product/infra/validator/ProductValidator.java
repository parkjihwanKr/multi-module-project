package com.memecommerce.product.infra.validator;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ProductValidator {

  public void validateCreate(Product product) {
    requireNonNull("product", product);
    requireNonBlank(ProductDdbConstants.FIELD_ID, product.getId());
    requireNonBlank(ProductDdbConstants.FIELD_USER_SUB, product.getUserSub());
    requireNonBlank(ProductDdbConstants.FIELD_NAME, product.getName());
    requireNonNull(ProductDdbConstants.FIELD_PRICE, product.getPrice());
    requireNonNull(ProductDdbConstants.FIELD_CREATED_AT, product.getCreatedAt());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, product.getUpdatedAt());
    requireNonNull(ProductDdbConstants.FIELD_VER, product.getVer());
    requireNonNull(ProductDdbConstants.FIELD_STATUS, product.getStatus());
    requireNonBlank(ProductDdbConstants.FIELD_STATUS_CREATED_AT, product.getStatusCreatedAt());
    requirePositive(ProductDdbConstants.FIELD_VER, product.getVer());
    requireValidSalePeriod(product.getSaleStartAt(), product.getSaleEndAt());
  }

  public void validateCreateTxn(CreateTxnCommand command, String id, Instant now){
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, id);
    requireNonBlank(ProductDdbConstants.FIELD_USER_SUB, command.getUserSub());
    requireNonBlank(ProductDdbConstants.FIELD_OWNER_NICKNAME, command.getOwnerNickname());
    requireNonBlank(ProductDdbConstants.FIELD_NAME, command.getName());
    requireNonNull(ProductDdbConstants.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbConstants.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbConstants.FIELD_TOTAL_QTY, command.getQuantity());
    requireNonNull(ProductDdbConstants.FIELD_CREATED_AT, now);
    requireNoBlankElements(ProductDdbConstants.FIELD_IMAGE_KEY_LIST, command.getImageKeyList());
    requireNoBlankElements(
        ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST, command.getCertificateKeyList());
    requireNoNullElements(ProductDdbConstants.FIELD_TAGS, command.getTags());
    requireNonNegativeIfPresent(
        ProductDdbConstants.FIELD_SEARCH_BOOST_SCORE, command.getSearchBoostScore());
    requireCoverImage(command.getCoverImageKey(), command.getImageKeyList());
  }

  public void validateUpdateTxn(UpdateTxnCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, command.getId());
    requireNonBlank(ProductDdbConstants.FIELD_USER_SUB, command.getUserSub());
    requireNonBlank(ProductDdbConstants.FIELD_OWNER_NICKNAME, command.getOwnerNickname());
    requireNonBlank(ProductDdbConstants.FIELD_NAME, command.getName());
    requireNonNull(ProductDdbConstants.FIELD_PRICE, command.getPrice());
    requirePositive(ProductDdbConstants.FIELD_PRICE, command.getPrice());
    requireNonBlank(ProductDdbConstants.FIELD_STATUS, command.getStatus());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, now);
    requireNonNull(ProductDdbConstants.FIELD_CREATED_AT, command.getCreatedAt());
    requirePositiveIfPresent(ProductDdbConstants.FIELD_TOTAL_QTY, command.getQuantity());
    requireNoBlankElements(ProductDdbConstants.FIELD_IMAGE_KEY_LIST, command.getImageKeyList());
    requireNoBlankElements(
        ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST, command.getCertificateKeyList());
    requireNoNullElements(ProductDdbConstants.FIELD_TAGS, command.getTags());
    requireNonNegativeIfPresent(
        ProductDdbConstants.FIELD_SEARCH_BOOST_SCORE, command.getSearchBoostScore());
    requireCoverImage(command.getCoverImageKey(), command.getImageKeyList());
  }

  public void validateUpdate(UpdateProductCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, command.getId());
    requireNonBlank(ProductDdbConstants.FIELD_USER_SUB, command.getUserSub());
    requireNonBlank(ProductDdbConstants.FIELD_NAME, command.getName());
    requireNonNull(ProductDdbConstants.FIELD_PRICE, command.getPrice());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, now);
  }

  public void validateUpdate(ApproveRejectProductCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, command.getId());
    requireNonBlank(ProductDdbConstants.FIELD_USER_SUB, command.getSub());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, now);
  }

  public void validateSoftDelete(
      SoftDeleteRestoreProductCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, command.getId());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, now);
  }

  public void validatePatchTags(PatchProductTagsCommand command, Instant now) {
    requireNonNull("command", command);
    requireNonBlank(ProductDdbConstants.FIELD_ID, command.getId());
    requireNonNull(ProductDdbConstants.FIELD_UPDATED_AT, now);
    requireNonNull(ProductDdbConstants.FIELD_TAGS, command.getProductTags());
    if (command.getProductTags().isEmpty()) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          ProductDdbConstants.FIELD_TAGS);
    }
    requireNoNullElements(ProductDdbConstants.FIELD_TAGS, command.getProductTags());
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
    requireNonBlank(ProductDdbConstants.FIELD_COVER_IMAGE_KEY, coverImageKey);
    if (!imageKeyList.contains(coverImageKey)) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          ProductDdbConstants.FIELD_COVER_IMAGE_KEY);
    }
  }

  public void requireValidSalePeriod(Instant saleStartAt, Instant saleEndAt) {
    if (saleStartAt == null || saleEndAt == null) {
      return;
    }
    if (!saleStartAt.isBefore(saleEndAt)) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          ProductDdbConstants.FIELD_SALE_START_AT + "은 "
              + ProductDdbConstants.FIELD_SALE_END_AT + "보다 이전이어야 합니다.");
    }
  }
}
