package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiFinalPolicy;
import java.util.Set;

public class RejectMemeEmojiFinalPolicyImplV1 implements RejectMemeEmojiFinalPolicy {
  private static final Set<MemeEmojiPackStatus> REJECTABLE = Set.of(
      MemeEmojiPackStatus.FINAL_PENDING,
      MemeEmojiPackStatus.FINAL_ADMIN_APPROVED,
      MemeEmojiPackStatus.FINAL_OWNER_APPROVED);

  @Override
  public void validateCanRejectFinal(boolean isAdmin, boolean isOwner, MemeEmojiPack memeEmojiPack) {
    // 1) ADMIN ?먮뒗 珥덉븞 ?뚯쑀?먮쭔 final 諛섎젮??李몄뿬?????덈룄濡?泥댄겕
    if (!isAdmin && !isOwner) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) ?꾩옱 ?곹깭媛 final 諛섎젮 ?먮쫫?먯꽌 ?덉슜?섎뒗 ?곹깭?몄? 泥댄겕
    if (!REJECTABLE.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    // 3) ?꾧뎔媛 ?대? 諛섎젮???ㅼ뿉??以묐났 諛섎젮???꾩냽 ?뱀씤???덉슜?섏? ?딅룄濡?留됯린
    if (memeEmojiPack.getFinalRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
