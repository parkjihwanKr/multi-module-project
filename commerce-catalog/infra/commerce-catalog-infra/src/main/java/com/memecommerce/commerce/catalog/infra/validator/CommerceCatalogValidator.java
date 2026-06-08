package com.memecommerce.commerce.catalog.infra.validator;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;

public class CommerceCatalogValidator {

  public void validateGetSummaryQuery(GetCommerceCatalogSummaryQuery query){

  }

  public void validateGetEmojiItemSummaryQuery(GetEmojiItemSummaryQuery query) {
    if (query == null) {
      throw new IllegalArgumentException("이모지 아이템 요약 조회 요청은 필수입니다.");
    }

    if (query.getSub() == null || query.getSub().isBlank()) {
      throw new IllegalArgumentException("사용자 식별자는 필수입니다.");
    }

    if (query.getType() != null && !CommerceCatalogType.EMOJI_ITEM.equals(query.getType())) {
      throw new IllegalArgumentException("나의 이모지 아이템 요약 조회는 EMOJI_ITEM 타입만 허용합니다.");
    }
  }
}
