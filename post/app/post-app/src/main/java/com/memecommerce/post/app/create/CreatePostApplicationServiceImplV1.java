package com.memecommerce.post.app.create;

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
public class CreatePostApplicationServiceImplV1 implements PostCreateApplicationServiceV1 {

  private final PostCommandServiceV1 commandService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    // 1) 게시글 생성 요청의 기본 정책을 검증
    policies.validateCreate(request.getTitle(), request.getContent());

    // 2) 요청 사용자 검증 후 게시글 파일 경로에 사용할 닉네임 조회
    String userSub = request.getSub();
    userQueryOutboundPort.validateUserOrThrow(userSub);
    String nickname = userQueryOutboundPort.getNickname(userSub);

    // 3) 게시글 생성 실패 시 정리할 파일 정보를 기본값으로 초기화
    EnqueueFileCleanupCommand cleanupHandle = EnqueueFileCleanupCommand.empty(userSub);
    boolean fileTaskDone = false;

    // 이미, S3에 이미지 또는 파일이 업로드 요청 및 성공 Response를 받은 상황이라 가정
    try {
      // 4) 요청에 포함된 업로드 이미지가 있으면 파일 도메인에 등록
      List<StoredFileRef> uploadedImages = registerUploadedImages(request, userSub, nickname);
      fileTaskDone = uploadedImages != null && !uploadedImages.isEmpty();

      // 5) 게시글 생성 실패에 대비해 업로드된 파일 정리 커맨드 구성
      cleanupHandle = toCleanupHandle(userSub, uploadedImages);

      // 6) 기존 imageKeyList와 신규 업로드 이미지 key를 병합
      List<String> imageKeyList = mergeImageKeys(request.getImageKeyList(), uploadedImages);

      // 7) 최종 이미지 key 목록을 포함해 게시글 생성
      Post post = commandService.create(
          CreatePostCommand.from(request).withImageKeyList(imageKeyList));

      // 8) 생성된 게시글을 응답 객체로 변환
      return CreatePostResponse.from(post);
    } catch (RuntimeException e) {
      // 9) 게시글 생성 실패 시 이미 등록된 파일을 비동기 정리 대상으로 등록
      enqueueCleanupQuietly(cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private List<StoredFileRef> registerUploadedImages(
      CreatePostRequest request, String userSub, String nickname) {
    // 1) 신규 업로드 이미지가 없으면 빈 목록 반환
    if (request.getImages() == null || request.getImages().isEmpty()) {
      return List.of();
    }

    // 2) 파일 도메인에 게시글 이미지 등록 요청
    return fileOutboundPort.createPostImageFiles(
        CreatePostImageFilesCommand.of(
            request.getImages(),
            userSub,
            nickname));
  }

  private static List<String> mergeImageKeys(
      List<String> requestedImageKeys, List<StoredFileRef> uploadedImages) {
    List<String> merged = new ArrayList<>();

    // 1) 요청에 직접 전달된 imageKeyList를 정리 후 병합
    if (requestedImageKeys != null) {
      requestedImageKeys.stream()
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }

    // 2) 신규 업로드 이미지의 저장 key를 정리 후 병합
    if (uploadedImages != null) {
      uploadedImages.stream()
          .map(StoredFileRef::getKey)
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }

    // 3) 중복 이미지 key를 제거한 최종 목록 반환
    return merged.stream().distinct().toList();
  }

  private static EnqueueFileCleanupCommand toCleanupHandle(
      String userSub, List<StoredFileRef> uploadedImages) {
    // 1) 정리 대상 업로드 이미지가 없으면 빈 커맨드 반환
    if (uploadedImages == null || uploadedImages.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    // 2) 파일 정리 대상이 되는 fileId 목록 추출
    List<String> skList = uploadedImages.stream()
        .map(StoredFileRef::getFileId)
        .filter(fileId -> fileId != null && !fileId.isBlank())
        .toList();

    // 3) 유효한 fileId가 없으면 빈 커맨드 반환
    if (skList.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    // 4) userSub와 fileId 목록을 기반으로 파일 정리 커맨드 생성
    return EnqueueFileCleanupCommand.of(
        userSub,
        Collections.nCopies(skList.size(), userSub),
        skList);
  }

  private void enqueueCleanupQuietly(
      EnqueueFileCleanupCommand cleanupHandle, boolean fileTaskDone) {
    // 1) 파일 작업이 없거나 정리 커맨드가 비어 있으면 정리 요청 생략
    if (!fileTaskDone || cleanupHandle == null || cleanupHandle.isEmpty()) {
      return;
    }

    try {
      // 2) 게시글 생성 실패로 인해 등록된 파일 정리 Outbox 발행
      fileOutboundPort.enqueuePostFileCleanupOutbox(cleanupHandle);
    } catch (RuntimeException ignore) {
      // 3) 파일 정리 실패 알림은 외부 모니터링에서 처리
    }
  }
}