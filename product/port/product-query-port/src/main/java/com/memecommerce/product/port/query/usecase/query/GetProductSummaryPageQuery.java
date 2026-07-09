package com.memecommerce.product.port.query.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.product.domain.entity.ProductStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductSummaryPageQuery {

  private final PageRequest pageRequest;
  private final String ownerSub;
  private final boolean mine;
  private final String index;
  private final boolean asc;
  private final ProductStatus status;
  private final String name;
  private final String namePrefix;
  private final Long priceFrom;
  private final Long priceTo;
  private final Long createdFrom;
  private final Long createdTo;
  private final Long updatedFrom;
  private final Long updatedTo;

  @Builder
  private GetProductSummaryPageQuery(
      PageRequest pageRequest,
      String ownerSub,
      boolean mine,
      String index,
      boolean asc,
      ProductStatus status,
      String name,
      String namePrefix,
      Long priceFrom,
      Long priceTo,
      Long createdFrom,
      Long createdTo,
      Long updatedFrom,
      Long updatedTo
  ) {
    this.pageRequest = pageRequest;
    this.ownerSub = ownerSub;
    this.mine = mine;
    this.index = index;
    this.asc = asc;
    this.status = status == null ? ProductStatus.ON_SALE : status;
    this.name = trimToNull(name);
    this.namePrefix = trimToNull(namePrefix);
    this.priceFrom = priceFrom;
    this.priceTo = priceTo;
    this.createdFrom = createdFrom;
    this.createdTo = createdTo;
    this.updatedFrom = updatedFrom;
    this.updatedTo = updatedTo;
  }

  public static GetProductSummaryPageQuery of(
      PageRequest pageRequest,
      String ownerSub,
      boolean mine,
      String index,
      Boolean asc,
      String status,
      String name,
      String namePrefix,
      Long priceFrom,
      Long priceTo,
      Long createdFrom,
      Long createdTo,
      Long updatedFrom,
      Long updatedTo
  ) {
    return GetProductSummaryPageQuery.builder()
        .pageRequest(pageRequest)
        .ownerSub(ownerSub)
        .mine(mine)
        .index(index)
        .asc(Boolean.TRUE.equals(asc))
        .status(parseStatus(status))
        .name(name)
        .namePrefix(namePrefix)
        .priceFrom(priceFrom)
        .priceTo(priceTo)
        .createdFrom(createdFrom)
        .createdTo(createdTo)
        .updatedFrom(updatedFrom)
        .updatedTo(updatedTo)
        .build();
  }

  public int pageSize() {
    return pageRequest == null ? 20 : pageRequest.clampSize(1, 100);
  }

  public String cursor() {
    return pageRequest == null ? null : pageRequest.getCursor();
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static ProductStatus parseStatus(String value) {
    String trimmed = trimToNull(value);
    return trimmed == null ? null : ProductStatus.from(trimmed);
  }
}