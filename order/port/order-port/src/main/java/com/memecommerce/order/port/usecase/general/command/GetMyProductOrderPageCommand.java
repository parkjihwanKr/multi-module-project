package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyProductOrderPageCommand {
  private final String sub;
  private final String status;
  private final PageRequest pageRequest;

  @Builder
  private GetMyProductOrderPageCommand(String sub, String status, PageRequest pageRequest) {
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = normalizeStatusOrNull(status);
    this.pageRequest = pageRequest;
  }

  // OrderServiceImplV1 내부 메서드 교체
  private String normalizeStatusOrNull(String rawStatus) {
    if (rawStatus == null) return null;

    String trimmed = rawStatus.trim();
    if (trimmed.isEmpty()) return null;

    // 저장값은 "code"로 통일
    for (OrderStatus s : OrderStatus.values()) {
      if (s.name().equalsIgnoreCase(trimmed) || s.getCode().equalsIgnoreCase(trimmed)) {
        return s.getCode();
      }
    }

    throw new OrderCustomException(
        OrderExceptionCode.INVALID_STATUS, "invalid status: " + rawStatus);
  }

}
