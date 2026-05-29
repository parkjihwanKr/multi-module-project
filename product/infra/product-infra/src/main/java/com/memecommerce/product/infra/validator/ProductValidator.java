package com.memecommerce.product.infra.validator;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;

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
