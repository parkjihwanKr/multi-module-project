package com.memecommerce.product.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.utils.UseCaseSupport;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteProductApplicationServiceImplV1
    implements DeleteProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 commandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  private final Clock clock;

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    // 1) 요청 시각 생성
    Instant now = Instant.now(clock);

    // 2) 호출자 식별 정보 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    // 3) 상품 조회
    Product product = queryService.getById(request.getId());

    // 4) 삭제/복원 정책 검증
    policies.validateDelete(request, now, userIdentitySnapshot, product);

    String catalogPayloadToJson =
        commerceCatalogOutboxOutboundPort.serialize(
            SerializeProductCatalogCommand.of(
                product.getId(), product.getName(), product.getDescription(),
                product.getPrice().toPlainString(), product.getColor().getCode(),
                product.getSize().getCode(), product.getUserSub(),
                product.getOwnerNickname(), product.getCoverImageKey(),
                product.getTags().stream().map(CatalogTag::getCode).toList(),
                product.isSearchable(), product.getSearchBoostScore(),
                product.getStatus().getCode(),
                UseCaseSupport.isoInstant(product.getCreatedAt()),
                UseCaseSupport.isoInstant(product.getSaleStartAt()),
                UseCaseSupport.isoInstant(product.getSaleEndAt())));
    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

    // 5) 삭제/복원 Command 생성
    SoftDeleteRestoreProductTxnCommand command =
        request.isFlags()
            ? SoftDeleteRestoreProductTxnCommand.softDelete(
            product.getId(),
            userIdentitySnapshot.getSub(),
            product.getStatus(),
            product.getVer(),
            now, catalogOutboxId, catalogPayloadToJson
        )
            : SoftDeleteRestoreProductTxnCommand.restore(
                product.getId(),
                userIdentitySnapshot.getSub(),
                product.getStatus(),
                product.getPreviousStatus(),
                product.getVer(),
                now, catalogOutboxId, catalogPayloadToJson
            );

    // 6) 상품 상태 변경
    SoftDeleteProductTxnResult afterResult =
        request.isFlags()
            ? commandService.softDelete(command)
            : commandService.restore(command);

    // 7) 상품 상태 변경 알림 발행
    sendProductStatusQuietly(
        request.isFlags()
            ? SendProductStatusCommand.softDeleted(
            afterResult.getSub(),
            afterResult.getSub(),
            afterResult.getId(),
            product.getName(),
            product.getOwnerNickname()
        )
            : SendProductStatusCommand.restored(
                afterResult.getSub(),
                afterResult.getSub(),
                afterResult.getId(),
                product.getName(),
                product.getOwnerNickname()
            )
    );
  }

  private void sendProductStatusQuietly(SendProductStatusCommand command) {
    try {
      notificationCommandOutboundPort.sendProductStatus(command);
    } catch (RuntimeException ignore) {
      // 상태 변경은 이미 반영되었고, 알림 재시도는 바깥 경계에서 처리한다.
    }
  }
}
