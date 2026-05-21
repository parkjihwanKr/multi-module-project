package com.memecommerce.emoji.app;

import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteEmojiApplicationServiceImplV1 implements DeleteEmojiApplicationServiceV1 {

  private final EmojiPolicies policies;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiCommandServiceV1 emojiCommandService;

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    // 1) 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getId());

    // 2) 이모지 검증
    //  - 삭제된 이모지에 삭제 요청 / 삭제되지 않은 이모지에 삭제 취소 요청을 할 때
    policies.validateSoftDelete(request, before);

    // 3) 요청
    //  - 저장되어있는 isDeleted를 반대로 하면 되니까, 이를 변수로 넘길 필요는 없음.
    if (request.isFlags()) emojiCommandService.softDelete(before.getId());
    else emojiCommandService.restore(before.getId());

    // 4) 소프트 딜리트 또는 재생 응답 반환
    return SoftDeleteEmojiPackResponse.noContent();
  }
}
