package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class UpdateTxnCommand {
  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final String status;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final List<ProductTag> tags;
  private final boolean searchable;
  private final String previousNormalizedName;
  private final Instant createdAt;

  public static UpdateTxnCommand from(
      Product before, UpdateProductCommand command, PatchProductRequest request) {
    return UpdateTxnCommand.builder()
        .id(command.getId())
        .userSub(command.getUserSub())
        .name(command.getName())
        .ownerNickname(command.getOwnerNickname())
        .description(command.getDescription())
        .status(ProductStatus.REVIEW_PENDING.getCode())
        .quantity(request.getQuantity())
        .price(command.getPrice())
        .category(command.getCategory())
        .color(command.getColor())
        .size(command.getSize())
        .coverImageKey(command.getCoverImageKey())
        .imageKeyList(command.getImageKeyList())
        .certificateKeyList(command.getCertificateKeyList())
        .isCertVisibility(Boolean.TRUE.equals(command.getCertVisibility()))
        .tags(command.getTags())
        .searchable(command.isSearchable())
        .previousNormalizedName(normalizeName(before.getName()))
        .createdAt(before.getCreatedAt())
        .build();
  }

  private static String normalizeName(String value) {
    if (value == null) {
      return "";
    }
    return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }
}
