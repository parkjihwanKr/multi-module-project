package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1{

  // 같은 도메인
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateMemeEmojiResponse create(CreateMemeEmojiRequest request) {
    // 1) 유저 검증
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 밈, 이모지 조회
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());

    // 3) 밈모지 생성
    CreateMemeEmojiCommand command = CreateMemeEmojiCommand.of(
        userIdentitySnapshot.getSub(), memeSnapshot.getId(), emojiSnapshot.getId(),
        request.getName(), request.getDescription(), request.getDetails());
    MemeEmoji memeEmoji = memeEmojiCommandService.create(command);

    // 4) 응답 반환
    return CreateMemeEmojiResponse.from(memeEmoji);
  }
}
