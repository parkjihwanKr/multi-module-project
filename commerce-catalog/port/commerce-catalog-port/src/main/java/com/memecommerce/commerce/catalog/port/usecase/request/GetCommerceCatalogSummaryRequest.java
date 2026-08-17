package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryRequest {

  private final PageRequest pageRequest;
  private final CommerceCatalogType type;
  private final CommerceCatalogStatus status;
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
    this.status = status == null || status.isBlank()
        ? CommerceCatalogStatus.ON_SALE
        : CommerceCatalogStatus.fromCode(status);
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
