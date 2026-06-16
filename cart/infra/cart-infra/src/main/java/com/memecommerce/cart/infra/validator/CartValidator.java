package com.memecommerce.cart.infra.validator;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class CartValidator {

  public CartValidator(){}

  public void validateCreate(Cart cart){
    if (cart == null
        || isBlank(cart.getId())
        || isBlank(cart.getUserSub())
        || cart.getItemType() == null
        || isBlank(cart.getItemId())
        || isBlank(cart.getTitle())
        || isBlank(cart.getThumbnailImageKey())
        || cart.getQuantity() <= 0L
        || isNegative(cart.getUnitPrice())
        || isNegative(cart.getTotalPrice())
        || cart.getCreatedAt() == null
        || cart.getUpdatedAt() == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD);
    }
  }

  public void validateId(String id) {
    if (isBlank(id))
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "id");
  }

  public void validateSub(String sub) {
    if (isBlank(sub))
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "sub");
  }

  public void validateGetSummaryPage(GetCartSummaryPageQuery query) {
    if (query == null
        || isBlank(query.getSub())
        || query.getPageRequest() == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD);
    }
  }
  public void validatePatchItemQuantity(
      PatchCartItemQuantityCommand command, Instant now){
    if (command == null
        || isBlank(command.getId())
        || command.getQuantity() <= 0L
        || isNegative(command.getUnitPrice())
        || isNegative(command.getTotalPrice())
        || command.getExpectedVer() == null
        || now == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD);
    }
  }

  public void validateIdList(List<String> idList) {
    // 1) ID 목록 존재 여부 검증
    if (idList == null || idList.isEmpty()) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_DELETE_ITEM_IDS);
    }

    // 2) ID 목록 내부의 빈 값 검증
    boolean hasBlank = idList.stream()
        .anyMatch(id -> id == null || id.isBlank());

    if (hasBlank) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "idList");
    }

    // 3) 장바구니 페이지 최대 개수 기준 검증
    if (idList.size() > 20) {
      throw new CartCustomException(CartExceptionCode.DELETE_ITEM_REQUEST_SIZE_MAX);
    }
  }

  public void validateFindAll(List<String> idList, String sub){
    // 1) ID 목록 존재 여부 검증
    if (idList == null || idList.isEmpty()) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_DELETE_ITEM_IDS);
    }

    // 2) ID 목록 내부의 빈 값 검증
    boolean hasBlank = idList.stream()
        .anyMatch(id -> id == null || id.isBlank());

    if (hasBlank) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "idList");
    }

    // 3) 장바구니 페이지 최대 개수 기준 검증
    if (idList.size() > 20) {
      throw new CartCustomException(CartExceptionCode.DELETE_ITEM_REQUEST_SIZE_MAX);
    }

    if(isBlank(sub)){
      throw new CartCustomException(CartExceptionCode.CART_ITEM_OWNER_MISMATCH);
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private boolean isNegative(BigDecimal value) {
    return value == null || value.signum() < 0;
  }
}
