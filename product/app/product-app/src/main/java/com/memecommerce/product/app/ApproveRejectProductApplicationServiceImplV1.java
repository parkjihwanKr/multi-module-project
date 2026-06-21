package com.memecommerce.product.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.utils.UseCaseSupport;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveRejectProductApplicationServiceImplV1
    implements ApproveRejectProductApplicationServiceV1 {
  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    // 1) 관리자 권한과 현재 상품 상태를 검증한다.
    final String id = request.getId();
    final String sub = request.getSub();
    final boolean flags = request.isFlags();

    userQueryOutboundPort.validAdminRole(sub);

    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    SerializeProductCatalogCommand serializeProductCatalogCommand =
        SerializeProductCatalogCommand.of(
            before.getId(),
            before.getName(),
            before.getDescription(),
            before.getPrice().toPlainString(),
            before.getColor().getCode(),
            before.getSize().getCode(),
            before.getUserSub(),
            before.getOwnerNickname(),
            before.getCoverImageKey(),
            before.getTags().stream().map(CatalogTag::getCode).toList(),
            before.isSearchable(),
            before.getSearchBoostScore(),
            before.getStatus().getCode(),
            UseCaseSupport.isoInstant(before.getCreatedAt()),
            UseCaseSupport.isoInstant(before.getSaleStartAt()),
            UseCaseSupport.isoInstant(before.getSaleEndAt()));
    String catalogPayloadToJson =
        commerceCatalogOutboxOutboundPort.serialize(
            flags
                ? serializeProductCatalogCommand.approve(ProductStatus.ACTIVE.getCode())
                : serializeProductCatalogCommand.reject(ProductStatus.REJECTED.getCode()));
    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();
    // 2) 승인 또는 반려 상태 변경을 먼저 반영한다.
    ApproveRejectProductTxnResult afterTxnResult =
        flags
            ? productCommandService.approve(
            ApproveRejectProductTxnCommand.of(sub, id, catalogOutboxId, catalogPayloadToJson))
            : productCommandService.reject(
                ApproveRejectProductTxnCommand.of(
                    sub, id, catalogOutboxId, catalogPayloadToJson));

    // 3) 상태 저장 이후의 알림 실패는 허용한다.
    sendProductStatusQuietly(
        flags
            ? SendProductStatusCommand.approved(
                before.getUserSub(), sub, afterTxnResult.getId(),
                before.getName(), before.getOwnerNickname())
            : SendProductStatusCommand.rejected(
                before.getUserSub(), sub, afterTxnResult.getId(),
                before.getName(), before.getOwnerNickname()));

    // 4) 최종 상태를 응답으로 반환한다.
    return ApproveRejectProductResponse.from(afterTxnResult, flags);
  }

  private void sendProductStatusQuietly(SendProductStatusCommand command) {
    try {
      notificationCommandOutboundPort.sendProductStatus(command);
    } catch (RuntimeException ignore) {
      // 상태 변경은 이미 반영되었고, 알림 재시도는 바깥 경계에서 처리한다.
    }
  }
}
