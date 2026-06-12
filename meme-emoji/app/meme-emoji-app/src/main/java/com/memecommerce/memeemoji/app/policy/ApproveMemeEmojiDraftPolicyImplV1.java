package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiDraftPolicy;
import java.util.Set;

public class ApproveMemeEmojiDraftPolicyImplV1 implements ApproveMemeEmojiDraftPolicy {
  private static final Set<MemeEmojiPackStatus> APPROVABLE = Set.of(
      MemeEmojiPackStatus.REVIEW_PENDING,
      MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED,
      MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED);

  @Override
  public void validateCanApproveDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack) {
    // 1) ADMIN ?먮뒗 ILLUSTRATOR留?draft ?뱀씤??李몄뿬?????덈룄濡?泥댄겕
    if (!isAdmin && !isIllustrator) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 2) ?꾩옱 ?곹깭媛 draft ?뱀씤 ?먮쫫?먯꽌 ?덉슜?섎뒗 ?곹깭?몄? 泥댄겕
    if (!APPROVABLE.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS, memeEmojiPack.getStatus().getCode());
    }
    // 3) ?꾧뎔媛 ?대? draft瑜?嫄곗젅??寃쎌슦?먮뒗 ?댄썑 ?뱀씤??留됯린
    if (memeEmojiPack.getDraftRejected()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    // 4) 媛숈? ??븷???대? ?뱀씤???곹깭?쇰㈃ 以묐났 ?뱀씤??留됯린
    if (isAdmin && memeEmojiPack.getDraftApprovedByAdmin()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (isIllustrator && memeEmojiPack.getDraftApprovedByIllustrator()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
  }
}
