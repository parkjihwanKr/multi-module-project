package com.memecommerce.commerce.catalog.port.search.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class GetCommerceCatalogNamePageQuery {

  // 정확 일치 GSI의 파티션 키와 직전 조회에서 받은 마지막 카탈로그 ID다.
  // 첫 조회의 afterCatalogId는 빈 문자열이다. 공개 API 커서와는 별개의 값이다.
  private final String nameKey;
  private final String afterCatalogId;
  private final int limit;

  private GetCommerceCatalogNamePageQuery(String nameKey, String afterCatalogId, int limit) {
    ValidationAssert.requireNonBlank("nameKey", nameKey);
    ValidationAssert.requireNonNull("afterCatalogId", afterCatalogId);
    if (!nameKey.matches("[a-f0-9]{64}")
        || afterCatalogId.length() > 256
        || limit < 1
        || limit > 50) {
      throw new IllegalArgumentException("상품명 페이지 조회 조건이 올바르지 않습니다.");
    }
    this.nameKey = nameKey;
    this.afterCatalogId = afterCatalogId;
    this.limit = limit;
  }

  public static GetCommerceCatalogNamePageQuery of(
      String nameKey, String afterCatalogId, int limit) {
    return new GetCommerceCatalogNamePageQuery(nameKey, afterCatalogId, limit);
  }
}
