package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.app.MarkCommerceCatalogPolicyViolationApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogModerationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;
import com.memecommerce.commerce.catalog.port.usecase.request.MarkCommerceCatalogPolicyViolationRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.MarkCommerceCatalogPolicyViolationResponse;
import java.time.Clock;
import java.util.Objects;

public final class MarkCommerceCatalogPolicyViolationApplicationServiceImplV1
    implements MarkCommerceCatalogPolicyViolationApplicationServiceV1 {
  private final CommerceCatalogModerationServiceV1 service;
  private final Clock clock;
  private final CommerceCatalogQueryServiceV1 queryService;

  public MarkCommerceCatalogPolicyViolationApplicationServiceImplV1(
      CommerceCatalogModerationServiceV1 service,
      CommerceCatalogQueryServiceV1 queryService,
      Clock clock) {
    this.service = Objects.requireNonNull(service);
    this.clock = Objects.requireNonNull(clock);
    this.queryService = Objects.requireNonNull(queryService);
  }

  @Override
  public MarkCommerceCatalogPolicyViolationResponse markPolicyViolation(
      MarkCommerceCatalogPolicyViolationRequest request) {
    // 1) 어드민 권한 검증
    boolean isAdmin = "ROLE_ADMIN".equals(request.getRole()) || "ADMIN".equals(request.getRole());
    if (!isAdmin) throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.ADMIN_REQUIRED);

    // 2) 카탈로그 상태와 공개 여부를 한 번의 조건부 갱신으로 변경한다.
    CommerceCatalog current = queryService.getById(request.getId());
    service.markPolicyViolation(
        new MarkCommerceCatalogPolicyViolationCommand(
            request.getId(),
            request.getSub(),
            clock.instant(),
            current.getCatalogType().getCode()));

    // 3) 최종 응답
    return new MarkCommerceCatalogPolicyViolationResponse(request.getId());
  }
}
