package com.memecommerce.product.app;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.port.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductApplicationServiceImplV1 implements CreateProductApplicationServiceV1 {

  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;


  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    // 1) 호출자 정보를 먼저 확인한다.
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    // 2) 상품 초안 생성 검증
    policies.validateCreateDraft(request, userIdentitySnapshot);

    // 2) 영속화 전에 파일 정리용 cleanup handle 을 준비한다.
    EnqueueProductFileCleanupCommand cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      cleanupHandle = fileOutboundPort.createProductFilesWithCleanupHandle(
          CreateProductFilesCommand.of(
              request.getCertificates(), request.getImages(),
              userIdentitySnapshot.getSub(), userIdentitySnapshot.getNickname()));
      fileTaskDone = cleanupHandle != null && !cleanupHandle.isEmpty();

      // 3) 상품, 재고, 이름 유니크 레코드를 한 번에 저장한다.
      CreateTxnResult created =
          productCommandService.create(
              CreateTxnCommand.from(request, userIdentitySnapshot.getNickname()));

      // 4) 저장이 끝난 초안 정보를 응답으로 반환한다.
      return CreateProductDraftResponse.from(created);
    } catch (Exception e) {
      // 5) 중간 실패 시 파일 정리는 outbox 로 위임한다.
      enqueueCleanupQuietly(cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private void enqueueCleanupQuietly(
      EnqueueProductFileCleanupCommand cleanupHandle, boolean fileTaskDone) {
    if (!fileTaskDone) return;
    try {
      fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
    } catch (Exception ignore) {
      // CloudWatch 알람은 바깥 경계에서 처리한다.
    }
  }
}
