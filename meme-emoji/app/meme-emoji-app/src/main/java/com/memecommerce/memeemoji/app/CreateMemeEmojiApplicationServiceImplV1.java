package com.memecommerce.memeemoji.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiImageRefAssembler;
import com.memecommerce.memeemoji.contract.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.constants.MemeEmojiPackConstants;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateMemeEmojiApplicationServiceImplV1
    implements CreateMemeEmojiApplicationServiceV1 {

  private final Clock clock;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 요청자 및 연결 대상 스냅샷 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot =
        emojiQueryOutboundPort.getSnapshotById(request.getEmojiId());

    // 2) 생성 정책 검증
    Instant now = getNow();
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
    policies.createDraft().validateCanCreateDraft(
        isAdmin,
        emojiPackSnapshot.isDerivative(),
        request,
        now);

    // 3) 초안 생성 요청 조립
    String memeEmojiPackId = generateId();
    List<FileSnapshot> fileSnapshots = fileOutboundPort.createMemeEmojiFile(
        CreateMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            memeEmojiPackId,
            request.getImageRequests().stream()
                .map(imageRequest -> CreateMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));
    String emojiIllustrator =
        userQueryOutboundPort.getNickname(emojiPackSnapshot.getOwnerSub());
    String catalogPayloadToJson =
        commerceCatalogOutboxOutboundPort.serialize(
            SerializeProductCatalogCommand.withImageKeyList(SerializeProductCatalogCommand.of(
                memeEmojiPackId,
                request.getName(),
                request.getDescription(),
                request.getPrice().toPlainString(),
                null,
                null,
                userIdentitySnapshot.getSub(),
                userIdentitySnapshot.getNickname(),
                null,
                request.getTags().stream().map(CatalogTag::getCode).toList(),
                request.getSearchable(),
                MemeEmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
                MemeEmojiPackStatus.REVIEW_PENDING.getCode(),
                UseCaseSupport.isoInstant(now),
                UseCaseSupport.isoInstant(request.getSaleStartAt()),
                UseCaseSupport.isoInstant(request.getSaleEndAt())),
                request.getImageRequests().stream().map(imageRequest -> imageRequest.getFileKey()).toList()));

    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

    CreateMemeEmojiDraftCommand command =
        CreateMemeEmojiDraftCommand.of(
            userIdentitySnapshot.getSub(),
            memeEmojiPackId,
            memeSnapshot.getId(),
            emojiPackSnapshot.getId(),
            emojiIllustrator,
            request.getName(),
            request.getDescription(),
            request.getDetails(),
            request.getPrice(),
            MemeEmojiImageRefAssembler.from(fileSnapshots, request.getImageRequests()),
            now,
            request.getSaleStartAt(),
            request.getSaleEndAt(),
            request.getTags(),
            request.getSearchable(),
            MemeEmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
            catalogOutboxId,
            catalogPayloadToJson);

    // 4) 초안 생성 및 알림 발송
    MemeEmojiPack memeEmojiPack = memeEmojiCommandService.createDraft(command);
    memeEmojiNotificationOrchestrator.sendCreateDraftNotifications(
        userIdentitySnapshot,
        memeSnapshot,
        emojiPackSnapshot,
        memeEmojiPack);

    return CreateMemeEmojiDraftResponse.from(memeEmojiPack);
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
