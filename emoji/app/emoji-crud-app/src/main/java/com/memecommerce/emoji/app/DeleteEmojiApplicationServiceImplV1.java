package com.memecommerce.emoji.app;

import com.memecommerce.emoji.app.payload.EmojiCatalogPayload;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCrudPackReaderV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.constants.EmojiPackConstants;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteEmojiApplicationServiceImplV1 implements DeleteEmojiApplicationServiceV1 {

  private final EmojiPolicies policies;
  private final EmojiCrudPackReaderV1 emojiQueryService;
  private final EmojiTxnServiceV1 emojiCommandService;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    EmojiPack before = emojiQueryService.getById(request.getId());
    policies.validateSoftDelete(request, user, before);

    EmojiPackStatus targetStatus = request.isFlags()
        ? EmojiPackStatus.DELETED
        : requirePreviousStatus(before);
    String catalogPayload = EmojiCatalogPayload.of(
        before.getId(), before.getName(), before.getDescription(), before.getPrice(), null, false,
        before.getOwnerSub(), before.getOwnerNickname(), before.getPrimaryImageKey(),
        before.getEmojiImageRefs().stream().map(ref -> ref.getFileKey()).toList(), before.getTags(),
        before.isSearchable(), EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE, targetStatus,
        before.getCreatedAt(), before.getSaleStartAt(), before.getSaleEndAt())
        .toJson(commerceCatalogOutboxOutboundPort);

    SoftDeleteEmojiPackTxnCommand command = SoftDeleteEmojiPackTxnCommand.of(
        before.getId(), before.getOwnerSub(), catalogPayload, before.getVer());
    if (request.isFlags()) {
      emojiCommandService.softDelete(command);
    } else {
      emojiCommandService.restore(command);
    }
    return SoftDeleteEmojiPackResponse.noContent();
  }

  private static EmojiPackStatus requirePreviousStatus(EmojiPack emojiPack) {
    EmojiPackStatus previousStatus = emojiPack.getPreviousStatus();
    return previousStatus == null ? EmojiPackStatus.REVIEW_PENDING : previousStatus;
  }
}
