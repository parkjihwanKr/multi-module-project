package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiFinalPolicy;
import java.util.Set;

public class ApproveMemeEmojiFinalPolicyImplV1 implements ApproveMemeEmojiFinalPolicy {
  private static final Set<MemeEmojiPackStatus> APPROVABLE = Set.of(
      MemeEmojiPackStatus.FINAL_PENDING,
      MemeEmojiPackStatus.FINAL_ADMIN_APPROVED,
      MemeEmojiPackStatus.FINAL_OWNER_APPROVED);

  @Override
  public void validateCanApproveFinal(boolean isAdmin, boolean isOwner, MemeEmojiPack memeEmojiPack) {
    // 1) ADMIN ?먮뒗 珥덉븞 ?뚯쑀?먮쭔 final ?뱀씤??李몄뿬?????덈룄濡?泥댄겕
    if (!isAdmin && !isOwner) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) ?꾩옱 ?곹깭媛 final ?뱀씤 ?먮쫫?먯꽌 ?덉슜?섎뒗 ?곹깭?몄? 泥댄겕
    if (!APPROVABLE.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    // 3) ?꾧뎔媛 ?대? final??嫄곗젅??寃쎌슦?먮뒗 ?댄썑 ?뱀씤??留됯린
    if (memeEmojiPack.getFinalRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 4) 媛숈? ??븷???대? ?뱀씤???곹깭?쇰㈃ 以묐났 ?뱀씤??留됯린
    if (isAdmin && memeEmojiPack.getFinalApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isOwner && memeEmojiPack.getFinalApprovedByOwner()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
