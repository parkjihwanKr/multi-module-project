package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiDraftPolicy;
import java.util.Set;

public class RejectMemeEmojiDraftPolicyImplV1 implements RejectMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiPackStatus> REJECTABLE = Set.of(
      MemeEmojiPackStatus.REVIEW_PENDING,
      MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack) {
    // 1) ADMIN ?먮뒗 ILLUSTRATOR留?draft 諛섎젮??李몄뿬?????덈룄濡?泥댄겕
    if (!isAdmin && !isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) ?꾩옱 ?곹깭媛 draft 諛섎젮 ?먮쫫?먯꽌 ?덉슜?섎뒗 ?곹깭?몄? 泥댄겕
    if (!REJECTABLE.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    // 3) ?꾧뎔媛 ?대? 諛섎젮???ㅼ뿉??以묐났 諛섎젮???꾩냽 ?뱀씤???덉슜?섏? ?딅룄濡?留됯린
    if (memeEmojiPack.getDraftRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 4) 揶쏆늿? ??釉????? ?諭???덈뼄筌?獄쏆꼶??에?獄쏅떽??????곸벉
    if (isAdmin && memeEmojiPack.getDraftApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isIllustrator && memeEmojiPack.getDraftApprovedByIllustrator()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
