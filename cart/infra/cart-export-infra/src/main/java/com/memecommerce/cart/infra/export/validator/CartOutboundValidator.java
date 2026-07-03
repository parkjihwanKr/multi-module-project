package com.memecommerce.cart.infra.export.validator;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import java.util.List;

public class CartOutboundValidator {

  public void validateSub(String sub){
    requireNonNull("sub", sub);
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

    if(sub.isBlank()){
      throw new CartCustomException(CartExceptionCode.CART_ITEM_OWNER_MISMATCH);
    }
  }

  public void validateId(String id) {
    if (id == null || id.isEmpty())
      throw new CartCustomException(CartExceptionCode.NOT_FOUND);
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
