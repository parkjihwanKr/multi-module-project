package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetProductSummaryPageRequest {
  private final PageRequest pageRequest;
  private final String ownerSub;
  private final Boolean mine;
  private final String index;
  private final Boolean asc;
  private final String status;
  private final String statusPrefix;
  private final String name;
  private final String namePrefix;
  private final Long priceFrom;
  private final Long priceTo;
  private final Long createdFrom;
  private final Long createdTo;
  private final Long updatedFrom;
  private final Long updatedTo;
  private final String categories;
  private final String tags;

  @Builder
  private GetProductSummaryPageRequest(
      PageRequest pageRequest,
      String ownerSub,
      Boolean mine,
      String index,
      Boolean asc,
      String status,
      String statusPrefix,
      String name,
      String namePrefix,
      Long priceFrom,
      Long priceTo,
      Long createdFrom,
      Long createdTo,
      Long updatedFrom,
      Long updatedTo,
      String categories,
      String tags) {
    this.pageRequest = pageRequest;
    this.ownerSub = ownerSub;
    this.mine = mine;
    this.index = index;
    this.asc = asc;
    this.status = status;
    this.statusPrefix = statusPrefix;
    this.name = name;
    this.namePrefix = namePrefix;
    this.priceFrom = priceFrom;
    this.priceTo = priceTo;
    this.createdFrom = createdFrom;
    this.createdTo = createdTo;
    this.updatedFrom = updatedFrom;
    this.updatedTo = updatedTo;
    this.categories = categories;
    this.tags = tags;
  }

  public static GetProductSummaryPageRequest of(
      String ownerSub,
      String cursor,
      String sizeRaw,
      String mineRaw,
      String statusRaw,
      String indexRaw,
      String ascRaw,
      String statusPrefixRaw,
      String nameRaw,
      String namePrefixRaw,
      String priceFromRaw,
      String priceToRaw,
      String createdFromRaw,
      String createdToRaw,
      String updatedFromRaw,
      String updatedToRaw,
      String categoriesRaw,
      String tagsRaw) {

    int size = PageRequestDefaults.DEFAULT_SIZE;
    if (sizeRaw != null && !sizeRaw.isBlank()) {
      size = Integer.parseInt(sizeRaw.trim());
    }

    return GetProductSummaryPageRequest.builder()
        .pageRequest(PageRequest.of(size, cursor))
        .ownerSub(ownerSub)
        .mine(Boolean.parseBoolean(mineRaw))
        .status(statusRaw)
        .index(indexRaw)
        .asc(parseBooleanObject(ascRaw))
        .statusPrefix(statusPrefixRaw)
        .name(nameRaw)
        .namePrefix(namePrefixRaw)
        .priceFrom(parseLong(priceFromRaw))
        .priceTo(parseLong(priceToRaw))
        .createdFrom(parseLong(createdFromRaw))
        .createdTo(parseLong(createdToRaw))
        .updatedFrom(parseLong(updatedFromRaw))
        .updatedTo(parseLong(updatedToRaw))
        .categories(categoriesRaw)
        .tags(tagsRaw)
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }

  private static Long parseLong(String value) {
    if (value == null || value.isBlank()) return null;
    return Long.parseLong(value.trim());
  }

  private static Boolean parseBooleanObject(String value) {
    if (value == null || value.isBlank()) return null;
    return Boolean.parseBoolean(value.trim());
  }
}
