package com.memecommerce.emoji.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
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
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiTxnServiceV1 emojiCommandService;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 1) 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getId());

    // 2) 이모지 검증
    //  - 삭제된 이모지에 삭제 요청 / 삭제되지 않은 이모지에 삭제 취소 요청을 할 때
    policies.validateSoftDelete(request, userIdentitySnapshot, before);

    // 3) CommerceCatalog serialize
    String catalogPayloadToJson
        = commerceCatalogOutboxOutboundPort.serialize(
            serializeCatalogPayload(request.isFlags(), before, userIdentitySnapshot));

    // 3) 요청
    //  - 저장되어있는 isDeleted를 반대로 하면 되니까, 이를 변수로 넘길 필요는 없음.
    SoftDeleteEmojiPackTxnCommand txnCommand
        = SoftDeleteEmojiPackTxnCommand.of(
            before.getId(), catalogPayloadToJson, before.getOwnerSub(), before.getVer());
    if (request.isFlags()) emojiCommandService.softDelete(txnCommand);
    else emojiCommandService.restore(txnCommand);

    // 4) 소프트 딜리트 또는 재생 응답 반환
    return SoftDeleteEmojiPackResponse.noContent();
  }

  private SerializeProductCatalogCommand serializeCatalogPayload(
      boolean flags,
      EmojiPack before,
      UserIdentitySnapshot userIdentitySnapshot
  ) {
    SerializeProductCatalogCommand command =
        SerializeProductCatalogCommand.of(
            before.getId(),
            before.getName(),
            before.getDescription(),
            before.getPrice().toPlainString(),
            null,
            null,
            before.getOwnerSub(),
            userIdentitySnapshot.getNickname(),
            before.getPrimaryImageKey(),
            before.getTags().stream().map(CatalogTag::getCode).toList(),
            before.isSearchable(),
            EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
            before.getStatus().getCode(),
            UseCaseSupport.isoInstant(before.getCreatedAt()),
            UseCaseSupport.isoInstant(before.getSaleStartAt()),
            UseCaseSupport.isoInstant(before.getSaleEndAt()));
    return flags
        ? command.softDelete(EmojiPackStatus.DELETED.getCode())
        : command.restore(EmojiPackStatus.REVIEW_PENDING.getCode());
  }
}
