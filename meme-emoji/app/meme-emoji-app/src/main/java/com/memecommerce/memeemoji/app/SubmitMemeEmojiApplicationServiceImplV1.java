package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiImageRefAssembler;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SubmitMemeEmojiApplicationServiceImplV1 implements SubmitMemeEmojiApplicationServiceV1{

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
    MemeEmoji before = memeEmojiTargetSnapshot.getMemeEmoji();

    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(userIdentitySnapshot.getRole());
    boolean isEmojiIllustrator =
        before.getEmojiIllustrator() != null
            && before.getEmojiIllustrator().equals(userIdentitySnapshot.getNickname());
    boolean isDeleted = before.getIsDeleted();
    policies.create().validateCanCreate(
        isIllustrator, isEmojiIllustrator, isDeleted, before.getStatus());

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
    MemeEmoji created = memeEmojiCommandService.create(
        CreateMemeEmojiCommand.of(
            request.getId(),
            before.getEmojiIllustrator(),
            before.getStatus(),
            calculateDefaultFee(before.getPrice()),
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
                fileSnapshot.getCreatedAt(),
                fileSnapshot.getSize()))
            .toList());
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmoji);
  }

  private BigDecimal calculateDefaultFee(BigDecimal price) {
    if (price == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "price");
    }
    return price.multiply(new BigDecimal("0.10")).setScale(0, RoundingMode.HALF_UP);
  }
}
