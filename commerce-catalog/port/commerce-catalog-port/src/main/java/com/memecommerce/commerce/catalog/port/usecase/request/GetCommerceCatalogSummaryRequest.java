package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageRequest;
import java.util.Arrays;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryRequest {

  private final PageRequest pageRequest;
  private final CommerceCatalogType type;
  private final CommerceCatalogStatus status;
  private final List<CommerceCatalogStatus> statuses;
  private final CommerceCatalogCategory category;
  private final List<CatalogTag> tags;
  private final boolean mine;
  private final String sub;

  @Builder
  public GetCommerceCatalogSummaryRequest(
      PageRequest pageRequest, String type, String status, String category, List<String> tags,
      boolean mine, String sub) {
    this.pageRequest = pageRequest;
    this.type = CommerceCatalogType.fromCode(type);
    this.statuses = parseStatuses(status);
    this.status = this.statuses.get(0);
    this.category = category == null || category.isBlank()
        ? CommerceCatalogCategory.ALL
        : CommerceCatalogCategory.fromCode(category);
    this.tags = CatalogTag.listOf(tags);
    this.mine = mine;
    if (mine && (sub == null || sub.isBlank())) {
      throw new IllegalArgumentException("mine=true 요청에는 인증 사용자 정보가 필요합니다.");
    }
    this.sub = mine ? sub.trim() : null;
  }

  private static List<CommerceCatalogStatus> parseStatuses(String status) {
    if (status == null || status.isBlank()) {
      return List.of(CommerceCatalogStatus.ON_SALE);
    }
    List<CommerceCatalogStatus> parsed = Arrays.stream(status.split(","))
        .map(String::trim)
        .filter(value -> !value.isBlank())
        .map(CommerceCatalogStatus::fromCode)
        .distinct()
        .toList();
    return parsed.isEmpty() ? List.of(CommerceCatalogStatus.ON_SALE) : parsed;
  }

  public static GetCommerceCatalogSummaryRequest of(PageRequest pageRequest, String type){
    return of(pageRequest, type, null);
  }

  public static GetCommerceCatalogSummaryRequest of(
      PageRequest pageRequest, String type, String status){
    return of(pageRequest, type, status, false, null);
  }

  public static GetCommerceCatalogSummaryRequest of(
      PageRequest pageRequest, String type, String status, String category){
    return of(pageRequest, type, status, category, false, null);
  }

  // legacy
  public static GetCommerceCatalogSummaryRequest of(
      PageRequest pageRequest, String type, String status, boolean mine, String sub){
    return GetCommerceCatalogSummaryRequest.builder()
        .pageRequest(pageRequest)
        .type(type)
        .status(status)
        .mine(mine)
        .sub(sub)
        .build();
  }

  public static GetCommerceCatalogSummaryRequest of(
      PageRequest pageRequest, String type, String status, String category, boolean mine, String sub){
    return of(pageRequest, type, status, category, List.of(), mine, sub);
  }

  public static GetCommerceCatalogSummaryRequest of(
      PageRequest pageRequest,
      String type,
      String status,
      String category,
      List<String> tags,
      boolean mine,
      String sub){
    return GetCommerceCatalogSummaryRequest.builder()
        .pageRequest(pageRequest)
        .type(type)
        .status(status)
        .category(category)
        .tags(tags)
        .mine(mine)
        .sub(sub)
        .build();
  }
}
