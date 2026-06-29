package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.contract.app.DeleteMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.contract.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteMemeEmojiApplicationServiceImplV1 implements
    DeleteMemeEmojiApplicationServiceV1 {

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  @Override
  public void softDeleteOrRestore(DeleteMemeEmojiRequest request) {
    // 0) 요청 값 추출
    final String sub = request.getSub();
    final String id = request.getId();
    final boolean flag = request.isDeleted();

    // 1) 사용자 신원을 확인
    userQueryOutboundPort.getIdentitySnapshot(sub);

    // 2) 대상 밈모지를 조회
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);

    // 3) 삭제/복구 정책을 검증
    boolean isOwner = memeEmojiPack.getOwnerSub().equals(sub);
    boolean allowDeleted = memeEmojiPack.getIsDeleted() != flag;
    policies.softDelete().validateCanSoftDelete(isOwner, allowDeleted);

    // 4) 삭제 플래그에 따라 soft delete 또는 restore 처리
    DeleteMemeEmojiCommand command = DeleteMemeEmojiCommand.of(id, flag);
    if (flag)  memeEmojiCommandService.softDelete(command);
    else       memeEmojiCommandService.restore(command);
  }
}
