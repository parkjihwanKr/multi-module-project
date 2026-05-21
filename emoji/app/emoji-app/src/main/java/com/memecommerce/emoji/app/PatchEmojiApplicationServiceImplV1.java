package com.memecommerce.emoji.app;

import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.app.support.ApproveEmojiPackNotificationSender;
import com.memecommerce.emoji.app.support.EmojiFileCleanupSupport;
import com.memecommerce.emoji.app.support.EmojiFileCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImageCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlan;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlanBuilder;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ReplacePrimaryEmojiImageResponse;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class PatchEmojiApplicationServiceImplV1 implements PatchEmojiApplicationServiceV1 {

  private final EmojiPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiCommandServiceV1 emojiCommandService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public PatchEmojiResponse patch(PatchEmojiRequest request) {
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    policies.validatePatch(request, userFileIdentitySnapshot, before);

    PatchEmojiImagePlan patchEmojiImagePlan =
        PatchEmojiImagePlanBuilder.build(
            fileOutboundPort, before, userFileIdentitySnapshot, request.getEmojiImageRequests());

    PatchEmojiPackCommand patchEmojiPackCommand = PatchEmojiPackCommand.of(
        request.getEmojiId(),
        request.getSub(),
        request.getName() == null ? before.getName() : request.getName(),
        request.getDescription() == null ? before.getDescription() : request.getDescription(),
        patchEmojiImagePlan.getEmojiImageCommands(),
        before.getVer());

    EmojiPack patchedEmojiPack;
    try {
      patchedEmojiPack = emojiCommandService.patch(patchEmojiPackCommand);
    } catch (RuntimeException e) {
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(), patchEmojiImagePlan.getNewFileKeys(),
          log);
      throw e;
    }

    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(), patchEmojiImagePlan.getOldFileKeys(),
        log);

    return PatchEmojiResponse.from(patchedEmojiPack);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    UserIdentitySnapshot identitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    EmojiPack before = emojiQueryService.getById(request.getId());

    policies.validateApprove(request, identitySnapshot, before);

    EmojiPack after =
        emojiCommandService.approve(ApproveEmojiPackCommand.from(request, before));

    ApproveEmojiPackNotificationSender.sendQuietly(
        notificationCommandOutboundPort, userQueryOutboundPort, after, log);
    return ApproveEmojiPackResponse.from(after);
  }

  @Override
  public PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request) {
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    policies.validatePatchImage(request, userFileIdentitySnapshot, before);
    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getImageId());

    List<FileSnapshot> newFileSnapshots = fileOutboundPort.createEmojiImageFiles(
        EmojiFileCommandSupport.toCreateEmojiFileCommandForPatchImage(
            userFileIdentitySnapshot, request));
    policies.validatePatchImageCreatedFileSnapshots(newFileSnapshots);
    FileSnapshot newFileSnapshot = newFileSnapshots.get(0);

    PatchEmojiPackImageCommand patchEmojiPackImageCommand = PatchEmojiPackImageCommand.of(
        request.getEmojiId(),
        request.getSub(),
        before.getName(),
        before.getDescription(),
        request.getImageId(),
        PatchEmojiImageCommandSupport.toPatchEmojiImageCommandsForPatchImage(
            before, request, newFileSnapshot, targetImageRef),
        before.getVer());

    EmojiImageRef patchedEmojiImageRef;
    try {
      patchedEmojiImageRef = emojiCommandService.patchImage(patchEmojiPackImageCommand);
    } catch (RuntimeException re) {
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(),
          List.of(newFileSnapshot.getKey()), log);
      throw re;
    }

    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(),
        List.of(targetImageRef.getFileKey()), log);

    return PatchEmojiImageResponse.from(patchedEmojiImageRef);
  }

  @Override
  public ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request) {
    EmojiPack before = emojiQueryService.getById(request.getEmojiPackId());

    policies.validateReplacePrimaryImage(request, before);

    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getEmojiImageId());
    if (Boolean.TRUE.equals(targetImageRef.isPrimary())) {
      return ReplacePrimaryEmojiImageResponse.from(before.getId(), targetImageRef);
    }

    List<PatchEmojiImageCommand> imageCommands =
        PatchEmojiImageCommandSupport.toReplacePrimaryImageCommands(
            before, request.getEmojiImageId());

    EmojiImageRef primaryImageRef = emojiCommandService.replacePrimaryImage(
        ReplacePrimaryEmojiImageCommand.of(
            before.getId(),
            request.getSub(),
            request.getEmojiImageId(),
            imageCommands,
            before.getVer()));
    return ReplacePrimaryEmojiImageResponse.from(before.getId(), primaryImageRef);
  }
}
