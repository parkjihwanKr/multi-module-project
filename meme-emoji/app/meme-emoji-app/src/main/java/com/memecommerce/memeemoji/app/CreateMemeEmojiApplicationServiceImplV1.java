package com.memecommerce.memeemoji.app;

import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.contract.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.settlement.port.export.SettlementConsentOutboundPortV1;
import lombok.RequiredArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
public class CreateMemeEmojiApplicationServiceImplV1
    implements CreateMemeEmojiApplicationServiceV1 {

  private static final String EMOJI_SOURCE_TYPE = "EMOJI";

  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final CommerceCatalogQueryOutboundPortV1 commerceCatalogQueryOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;
  private final ProfanityFilter profanityFilter;
  private final SettlementConsentOutboundPortV1 settlementConsent;

  public CreateMemeEmojiApplicationServiceImplV1(MemeEmojiCommandServiceV1 memeEmojiCommandService,
      CommerceCatalogQueryOutboundPortV1 commerceCatalogQueryOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort,
      MemeQueryOutboundPortV1 memeQueryOutboundPort, EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator, ProfanityFilter profanityFilter) {
    this(memeEmojiCommandService, commerceCatalogQueryOutboundPort, commerceCatalogOutboxOutboundPort,
        memeQueryOutboundPort, emojiQueryOutboundPort, userQueryOutboundPort,
        memeEmojiNotificationOrchestrator, profanityFilter, userId -> true);
  }

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    settlementConsent.requireSubmissionConsent(request.getSub());
    // 1) 이모지 팩 카탈로그 존재 여부 확인
    CommerceCatalogSnapshot emojiPackCatalog = commerceCatalogQueryOutboundPort.getSnapshotByTarget(
        GetCommerceCatalogQuery.of(request.getEmojiPackId(), EMOJI_SOURCE_TYPE));

    // 2) 밈 존재 여부 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    if (!"ACTIVE".equals(memeSnapshot.getStatus())
        || Boolean.TRUE.equals(memeSnapshot.getIsDeleted())
        || !Boolean.TRUE.equals(memeSnapshot.getAllowDerivative())
        || !Boolean.TRUE.equals(memeSnapshot.getAllowCommercialUse())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.INVALID_ARGUMENT, "사용할 수 없는 밈입니다. 목록을 새로고침해 주세요.");
    }
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(request.getEmojiPackId());

    // 3) 요청자와 이모지 팩 소유 일러스트레이터의 권한을 확인한다.
    UserIdentitySnapshot requester = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    UserIdentitySnapshot illustrator =
        userQueryOutboundPort.getIdentitySnapshot(emojiPackCatalog.getOwnerSub());

    // 4) 비속어 확인
    validateNoProfanity(request.getDescription(), "description");

    // 5) 밈모지 생성
    String memeEmojiId = commerceCatalogOutboxOutboundPort.generateId();
    String memeEmojiName = "밈모지-" + UUID.randomUUID();
    String catalogPayload = commerceCatalogOutboxOutboundPort.serialize(
        SerializeProductCatalogCommand.ofMemeEmojiDraft(
            memeEmojiId, memeEmojiName, request.getDescription(), request.getSub(),
            userQueryOutboundPort.getNickname(request.getSub()), java.util.List.of(), "REVIEW_PENDING",
            Instant.now().toString()));
    var created = memeEmojiCommandService.createDraft(CreateMemeEmojiDraftCommand.of(
        request.getSub(),
        request.getMemeId(),
        request.getEmojiPackId(),
        request.getDescription(),
        request.getOwnerNickname(),
        illustrator.getNickname(),
        memeEmojiName), memeEmojiId, catalogPayload);

    // 6) 일러스트레이터와 관리자에게 초안 승인 요청을 알린다.
    memeEmojiNotificationOrchestrator.sendCreateDraftNotifications(
        requester, memeSnapshot, emojiPackSnapshot, created);

    // 7) 생성 결과 반환
    return CreateMemeEmojiDraftResponse.from(created);
  }

  private void validateNoProfanity(String text, String fieldName) {
    if (profanityFilter.contains(text)) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.INVALID_ARGUMENT, fieldName + "에 비속어를 포함할 수 없습니다.");
    }
  }
}
