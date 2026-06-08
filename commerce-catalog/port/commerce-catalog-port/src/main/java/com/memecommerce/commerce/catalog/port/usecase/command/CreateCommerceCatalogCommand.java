package com.memecommerce.commerce.catalog.port.usecase.command;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommerceCatalogCommand {

  private final Long viewCount;
  private final CommerceCatalogSourceType sourceType;

  @Builder
  private CreateCommerceCatalogCommand(Long viewCount, CommerceCatalogSourceType sourceType) {
    if (!sourceType.equals(CommerceCatalogSourceType.PRODUCT))
      viewCount = 0L;
    this.viewCount = viewCount;
    this.sourceType = sourceType;
  }

  public static CreateCommerceCatalogCommand from(){
    return CreateCommerceCatalogCommand.builder().build();
  }
}
