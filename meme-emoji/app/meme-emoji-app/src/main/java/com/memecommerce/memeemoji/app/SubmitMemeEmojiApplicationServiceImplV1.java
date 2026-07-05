package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiImageRefAssembler;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.contract.app.SubmitMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.contract.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SubmitMemeEmojiApplicationServiceImplV1 implements
    SubmitMemeEmojiApplicationServiceV1 {

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;


  @Override
  public SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request) {
    // 1) 요청 사용자의 신원과 파일 처리 권한 정보를 먼저 확인
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 기존 meme-emoji 상태를 조회하고 생성 가능 여부를 검증
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = memeEmojiTargetSnapshot.getMemeEmojiPack();

    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(userIdentitySnapshot.getRole());
    boolean isEmojiIllustrator =
        before.getEmojiIllustrator() != null
            && before.getEmojiIllustrator().equals(userIdentitySnapshot.getNickname());
    boolean isDeleted = before.getIsDeleted();
    policies.create().validateCanCreate(
        isIllustrator, isEmojiIllustrator, isDeleted, before.getStatus(), before.getRequestLimit());

    // 4) 업로드한 이미지 메타를 file BC 에 전달해 실제 파일을 생성
    List<FileSnapshot> fileSnapshots = fileOutboundPort.createMemeEmojiFile(
        CreateMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> CreateMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 5) draft 승인 완료 상태를 final 대기 상태로 넘기기 위해 create command 를 수행
    MemeEmojiPack created = memeEmojiCommandService.submitFinals(
        CreateMemeEmojiCommand.of(
            request.getId(),
            before.getEmojiIllustrator(),
            before.getStatus(),
            before.getPrice(),
            MemeEmojiImageRefAssembler.from(fileSnapshots, request.getImageRequests())));

    // 6) 최종안 이미지가 등록되었음을 밈모지 생성자에게 알림
    //    - 이 단계는 이모지 담당자가 최종안을 이미지와 함께 올린 시점
    //    - 생성자는 이 알림을 보고 최종 승인/반려를 진행
    memeEmojiNotificationOrchestrator.sendFinalProposalCreatedNotification(
        userIdentitySnapshot,
        memeEmojiTargetSnapshot.getMemeSnapshot(),
        memeEmojiTargetSnapshot.getEmojiPackSnapshot(),
        created);

    // 7) 파일 응답까지 포함한 최종 응답을 반환
    return SubmitMemeEmojiFinalsResponse.from(
        created,
        fileSnapshots.stream()
            .map(fileSnapshot -> SubmitMemeEmojiFinalsResponse.ImageFileResponse.of(
                fileSnapshot.getId(),
                fileSnapshot.getBucket(),
                fileSnapshot.getKey(),
                fileSnapshot.getContentType(),
                Instant.parse(fileSnapshot.getCreatedAt()),
                fileSnapshot.getSize()))
            .toList());
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmojiPack.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(memeEmojiPack.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }
}
