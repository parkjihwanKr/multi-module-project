package com.memecommerce.cart.port.usecase.request;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class HardDeleteCartRequest {

  private final String sub;
  private final List<String> itemIdList;

  @Builder
  private HardDeleteCartRequest(String sub, List<String> itemIdList) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    if (itemIdList == null || itemIdList.isEmpty())
      throw new CartCustomException(CartExceptionCode.REQUIRED_DELETE_ITEM_IDS);
    if (itemIdList.size() > 20)
      throw new CartCustomException(CartExceptionCode.DELETE_ITEM_REQUEST_SIZE_MAX);
    ValidationAssert.requireNoBlankElements("itemIdList", itemIdList);
    if (Set.copyOf(itemIdList).size() != itemIdList.size())
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "중복된 장바구니 아이템 ID가 포함되어 있습니다.");
    this.itemIdList = List.copyOf(itemIdList);
  }

  public static HardDeleteCartRequest of(
      String sub, List<String> itemIdList) {
    return HardDeleteCartRequest.builder()
        .sub(sub)
        .itemIdList(itemIdList)
        .build();
  }
}
