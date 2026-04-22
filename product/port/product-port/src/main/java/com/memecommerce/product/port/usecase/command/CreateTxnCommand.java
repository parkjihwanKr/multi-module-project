package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class CreateTxnCommand {
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;

  public static CreateTxnCommand from(CreateProductDraftRequest request, String nickname) {
    return CreateTxnCommand.builder()
        .userSub(request.getUserSub())
        .name(request.getName())
        .ownerNickname(nickname)
        .description(request.getDescription())
        .quantity(request.getQuantity())
        .price(request.getPrice())
        .categories(request.getCategories())
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .isCertVisibility(false)
        .build();
  }
}
