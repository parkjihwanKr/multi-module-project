package com.memecommerce.commerce.catalog.infra.service;

import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogModerationDdbAdapterV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogModerationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;
import java.util.Objects;

public final class CommerceCatalogModerationServiceImplV1 implements CommerceCatalogModerationServiceV1 {
  private final CommerceCatalogModerationDdbAdapterV1 adapter;
  public CommerceCatalogModerationServiceImplV1(CommerceCatalogModerationDdbAdapterV1 adapter) { this.adapter = Objects.requireNonNull(adapter); }
  @Override
  public void markPolicyViolation(MarkCommerceCatalogPolicyViolationCommand command) { adapter.markPolicyViolation(Objects.requireNonNull(command)); }
}
