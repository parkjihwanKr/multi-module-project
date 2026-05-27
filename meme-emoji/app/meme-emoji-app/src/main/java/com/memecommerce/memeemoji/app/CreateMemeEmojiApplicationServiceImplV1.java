package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.port.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateMemeEmojiApplicationServiceImplV1 implements
    CreateMemeEmojiApplicationServiceV1 {
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원 정보를 먼저 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 연결된 meme/emoji 가 실제로 존재하는지 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(request.getEmojiId());
    boolean isDerivative = emojiPackSnapshot.isDerivative();

    // 3) draft 생성 정책 기준으로 권한과 파생 여부를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
    policies.createDraft().validateCanCreateDraft(isAdmin, isDerivative);

    // 4) emoji 소유자의 닉네임을 illustrator 정보로 사용
    String emojiIllustrator = userQueryOutboundPort.getNickname(emojiPackSnapshot.getOwnerSub());

    // 5) draft 생성 command 를 만들고 실제 draft 를 생성
    CreateMemeEmojiDraftCommand command = CreateMemeEmojiDraftCommand.of(
        userIdentitySnapshot.getSub(), memeSnapshot.getId(),
        emojiPackSnapshot.getId(), emojiIllustrator,
        request.getName(), request.getDescription(),
        request.getDetails(), request.getAmount(), request.getPrice());
    MemeEmojiPack memeEmojiPack = memeEmojiCommandService.createDraft(command);

    // 6) draft 생성 이후 emoji 담당자와 관리자에게 작업 요청 알림을 전송
    memeEmojiNotificationOrchestrator.sendCreateDraftNotifications(
        userIdentitySnapshot, memeSnapshot, emojiPackSnapshot, memeEmojiPack);

    // 7) 생성 결과를 응답 모델로 변환해 반환
    return CreateMemeEmojiDraftResponse.from(memeEmojiPack);
  }
}
