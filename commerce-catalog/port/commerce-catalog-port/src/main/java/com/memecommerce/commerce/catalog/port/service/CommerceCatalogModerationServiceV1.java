package com.memecommerce.commerce.catalog.port.service;

import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;

public interface CommerceCatalogModerationServiceV1 {
  void markPolicyViolation(MarkCommerceCatalogPolicyViolationCommand command);
}
