package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class CreateTxnCommand {
  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductStatus status;
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final List<CatalogTag> tags;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String catalogPayload;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  public static CreateTxnCommand from(
      CreateProductDraftRequest request, String id, String nickname,
      ProductStatus status, long searchBoostScore, Instant now, String catalogPayloadJson) {
    return CreateTxnCommand.builder()
        .id(id)
        .userSub(request.getUserSub())
        .name(request.getName())
        .ownerNickname(nickname)
        .description(request.getDescription())
        .quantity(request.getQuantity())
        .price(request.getPrice())
        .status(status)
        .category(request.getCategory())
        .color(request.getColor())
        .size(request.getSize())
        .tags(request.getTags())
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .isCertVisibility(false)
        .searchable(request.isSearchable())
        .searchBoostScore(searchBoostScore)
        .catalogPayload(catalogPayloadJson)
        .createdAt(now)
        .updatedAt(now)
        .saleStartAt(request.getSaleStartAt())
        .saleEndAt(request.getSaleEndAt())
        .build();
  }
}
