package com.memecommerce.post.app.softdelete;

import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.app.SoftDeleteOrRestorePostApplicationServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.service.PostTxnServiceV1;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import com.memecommerce.post.port.usecase.request.SoftDeleteOrRestorePostRequest;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SoftDeleteOrRestorePostApplicationServiceImplV1
    implements SoftDeleteOrRestorePostApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;
  private final PostTxnServiceV1 txnService;
  private final PostPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePostRequest request){
    // 1) 게시글 조회
    Post before = queryService.get(request.getId());

    // 2) 게시글 작성자 조회
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 3) 게시글 삭제/복구 정책 검증
    policies.validateSoftDeleteOrRestore(
        before.getAccessLevel(), userIdentitySnapshot.getRole(),
        request.isFlags(), before.getDeletedAt());

    // 4) 게시글 소프트 딜리트/복구 요청
    SoftDeleteOrRestoreCommand command = SoftDeleteOrRestoreCommand.from(request);
    if(request.isFlags()) txnService.softDelete(command);
    else txnService.restore(command);
  }
}
