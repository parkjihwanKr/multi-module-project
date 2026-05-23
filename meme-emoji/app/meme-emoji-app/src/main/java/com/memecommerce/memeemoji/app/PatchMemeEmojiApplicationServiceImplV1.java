package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiImageRefAssembler;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchMemeEmojiApplicationServiceImplV1 implements PatchMemeEmojiApplicationServiceV1{

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 수정 대상 엔티티를 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmoji before = memeEmojiTargetSnapshot.getMemeEmoji();

    // 2) patch 정책 기준으로 소유권과 상태를 검증
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    boolean isDeleted = before.getIsDeleted();
    MemeEmojiStatus status = before.getStatus();
    policies.patch().validateCanPatch(isOwner, isDeleted, status);

    // 3) 기존 meme-emoji 이미지 파일을 요청 기준으로 교체
    List<FileSnapshot> fileSnapshots = fileOutboundPort.replaceMemeEmojiFile(
        PatchMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> PatchMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 4) patch command 를 수행해 수정 내용과 상태를 반영
    MemeEmoji patched = memeEmojiCommandService.patch(
        PatchMemeEmojiCommand.of(
            request.getId(),
            userIdentitySnapshot.getSub(),
            request.getName(),
            request.getDescription(),
            request.getDetails(),
            MemeEmojiImageRefAssembler.from(fileSnapshots, request.getImageRequests())));

    // 5) 수정 결과를 응답 모델로 변환해 반환
    return PatchMemeEmojiResponse.from(patched);
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmoji);
  }
}
