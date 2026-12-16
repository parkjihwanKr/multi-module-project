package com.memecommerce.product.port.query.usecase.query;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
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
  private final List<ProductCategory> categories;
  private final List<CatalogTag> tags;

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
      Long updatedTo,
      List<ProductCategory> categories,
      List<CatalogTag> tags) {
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
    this.categories = categories == null ? List.of() : List.copyOf(categories);
    this.tags = tags == null ? List.of() : List.copyOf(tags);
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
      Long updatedTo,
      String categories,
      String tags) {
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
        .categories(parseCategories(categories))
        .tags(parseTags(tags))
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

  private static List<ProductCategory> parseCategories(String value) {
    return parseCodes(value).stream()
        .map(ProductCategory::from)
        .filter(category -> category != ProductCategory.ALL)
        .distinct()
        .toList();
  }

  private static List<CatalogTag> parseTags(String value) {
    return parseCodes(value).stream()
        .filter(code -> !"ALL".equals(code))
        .map(CatalogTag::fromCode)
        .distinct()
        .toList();
  }

  private static List<String> parseCodes(String value) {
    String normalized = trimToNull(value);
    if (normalized == null) {
      return List.of();
    }
    List<String> codes =
        Arrays.stream(normalized.split("[,&]"))
            .map(String::trim)
            .filter(code -> !code.isEmpty())
            .map(code -> code.toUpperCase(Locale.ROOT))
            .toList();
    return codes.contains("ALL") ? List.of() : codes;
  }
}
