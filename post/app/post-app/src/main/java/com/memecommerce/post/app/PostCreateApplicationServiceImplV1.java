package com.memecommerce.post.app;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.app.PostCreateApplicationServiceV1;
import com.memecommerce.post.port.service.PostCommandServiceV1;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostCreateApplicationServiceImplV1 implements PostCreateApplicationServiceV1 {
  private final PostCommandServiceV1 commandService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    policies.validateCreate(request);

    String userSub = request.getSub();
    userQueryOutboundPort.validateUserOrThrow(userSub);
    String nickname = userQueryOutboundPort.getNickname(userSub);

    EnqueueFileCleanupCommand cleanupHandle = EnqueueFileCleanupCommand.empty(userSub);
    boolean fileTaskDone = false;

    try {
      List<StoredFileRef> uploadedImages = registerUploadedImages(request, userSub, nickname);
      fileTaskDone = uploadedImages != null && !uploadedImages.isEmpty();
      cleanupHandle = toCleanupHandle(userSub, uploadedImages);

      List<String> imageKeyList = mergeImageKeys(request.getImageKeyList(), uploadedImages);
      Post post = commandService.create(
          CreatePostCommand.from(request).withImageKeyList(imageKeyList));

      return CreatePostResponse.from(post);
    } catch (RuntimeException e) {
      enqueueCleanupQuietly(cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private List<StoredFileRef> registerUploadedImages(
      CreatePostRequest request, String userSub, String nickname) {
    if (request.getImages() == null || request.getImages().isEmpty()) {
      return List.of();
    }

    return fileOutboundPort.createPostImageFiles(
        CreatePostImageFilesCommand.of(
            request.getImages(),
            userSub,
            nickname));
  }

  private static List<String> mergeImageKeys(
      List<String> requestedImageKeys, List<StoredFileRef> uploadedImages) {
    List<String> merged = new ArrayList<>();
    if (requestedImageKeys != null) {
      requestedImageKeys.stream()
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }
    if (uploadedImages != null) {
      uploadedImages.stream()
          .map(StoredFileRef::getKey)
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }
    return merged.stream().distinct().toList();
  }

  private static EnqueueFileCleanupCommand toCleanupHandle(
      String userSub, List<StoredFileRef> uploadedImages) {
    if (uploadedImages == null || uploadedImages.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    List<String> skList = uploadedImages.stream()
        .map(StoredFileRef::getFileId)
        .filter(fileId -> fileId != null && !fileId.isBlank())
        .toList();
    if (skList.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    return EnqueueFileCleanupCommand.of(
        userSub,
        Collections.nCopies(skList.size(), userSub),
        skList);
  }

  private void enqueueCleanupQuietly(
      EnqueueFileCleanupCommand cleanupHandle, boolean fileTaskDone) {
    if (!fileTaskDone || cleanupHandle == null || cleanupHandle.isEmpty()) {
      return;
    }

    try {
      fileOutboundPort.enqueuePostFileCleanupOutbox(cleanupHandle);
    } catch (RuntimeException ignore) {
      // 파일 정리 실패 알림은 외부 모니터링에서 다룬다.
    }
  }
}
