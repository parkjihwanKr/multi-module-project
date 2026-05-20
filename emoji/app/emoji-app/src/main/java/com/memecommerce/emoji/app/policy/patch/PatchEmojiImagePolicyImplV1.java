package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;

public class PatchEmojiImagePolicyImplV1 implements PatchEmojiImagePolicy{

  @Override
  public void validate(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before){
    // 2) 수정 가능한 상태인지 확인 - PENDING || ACTIVE 상태도 수정 가능
    // - 대신 ACTIVE 상태에서 다시 'PENDING'으로 변경
    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
  }
}
