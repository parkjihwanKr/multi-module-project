package com.memecommerce.commerce.catalog.port.usecase.response;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageResult;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryResponse {
  private final String type;
  private final String targetId;
  private final String targetName;
  private final String price;
  private final List<String> tags;
  private final String categories;
  private final List<String> color;
  private final String status;
  private final String saleStartAt;
  private final String saleEndAt;
  private final String targetSaleStartAt;
  private final String targetSaleEndAt;
  private final String thumbnailImageKey;
  private final List<String> imageKeyList;

  @Builder
  private GetCommerceCatalogSummaryResponse(
      String type,
      String targetId,
      String targetName,
      String price,
      List<String> tags,
      String categories,
      List<String> color,
      String status,
      String saleStartAt,
      String saleEndAt,
      String targetSaleStartAt,
      String targetSaleEndAt,
      String thumbnailImageKey,
      List<String> imageKeyList) {
    this.type = type;
    this.targetId = targetId;
    this.targetName = targetName;
    this.price = price;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.categories = categories;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.status = status;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.targetSaleStartAt = targetSaleStartAt;
    this.targetSaleEndAt = targetSaleEndAt;
    this.thumbnailImageKey = thumbnailImageKey;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
  }

  public static PageResult<GetCommerceCatalogSummaryResponse> listOf(
      PageResult<CommerceCatalog> pageResult) {
    if (pageResult == null) return PageResult.empty();
    return pageResult.mapItems(GetCommerceCatalogSummaryResponse::from);
  }

  public static GetCommerceCatalogSummaryResponse from(CommerceCatalog catalog) {
    return GetCommerceCatalogSummaryResponse.builder()
        .type(catalog.getSourceType().getCode())
        .targetId(catalog.getSourceId())
        .targetName(catalog.getName())
        .price(catalog.getPrice() == null ? null : catalog.getPrice().toPlainString())
        .tags(catalog.getTags().stream().map(CatalogTag::getCode).toList())
        .categories(catalog.getCategory().getCode())
        .color(catalog.getColor().stream().map(value -> value.getCode()).toList())
        .status(catalog.getStatus().getCode())
        .saleStartAt(isoInstant(catalog.getSaleStartAt()))
        .saleEndAt(isoInstant(catalog.getSaleEndAt()))
        .targetSaleStartAt(isoInstant(catalog.getSaleStartAt()))
        .targetSaleEndAt(isoInstant(catalog.getSaleEndAt()))
        .thumbnailImageKey(catalog.getThumbnailImageKey())
        .imageKeyList(catalog.getImageKeyList())
        .build();
  }

  private static String isoInstant(Instant value) {
    return value == null ? null : value.toString();
  }
}
