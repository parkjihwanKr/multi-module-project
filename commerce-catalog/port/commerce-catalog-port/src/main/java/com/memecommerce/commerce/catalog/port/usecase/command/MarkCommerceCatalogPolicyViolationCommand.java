package com.memecommerce.commerce.catalog.port.usecase.command;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;

@Getter
public final class MarkCommerceCatalogPolicyViolationCommand {
  private final String id;
  private final String actorSub;
  private final String sourceType;
  private final String catalogType;
  private final Instant occurredAt;

  public MarkCommerceCatalogPolicyViolationCommand(String id, String actorSub, Instant occurredAt, String catalogType) {
    this.id = ValidationAssert.requireNonBlank("id", id).trim();
    this.actorSub = ValidationAssert.requireNonBlank("actorSub", actorSub).trim();
    this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    int separator = this.id.indexOf('#');
    if (separator <= 0 || separator == this.id.length() - 1)
      throw new IllegalArgumentException("카탈로그 ID는 SOURCE_TYPE#원본ID 형식이어야 합니다.");
    var type = CommerceCatalogSourceType.fromCode(this.id.substring(0, separator));
    this.sourceType = type.getCode();
    this.catalogType = CommerceCatalogType.fromCode(catalogType).getCode();
  }
}
