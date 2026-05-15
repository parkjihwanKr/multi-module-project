package com.memecommerce.post.app.create;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.app.support.PostImageFileSupport;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.port.app.CreatePostApplicationServiceV1;
import com.memecommerce.post.port.service.PostCommandServiceV1;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreatePostApplicationServiceImplV1 implements CreatePostApplicationServiceV1 {
  private final PostCommandServiceV1 commandService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    // 1) 요청 사용자 식별자 추출
    String userSub = request.getSub();

    // 2) 사용자 식별 정보 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(userSub);

    // 3) 게시글 생성 정책 검증 및 접근 레벨 변환
    PostAccessLevel accessLevel = policies.validateCreate(
        request.getTitle(),
        request.getContent(),
        request.getAccessLevel(),
        userIdentitySnapshot.getRole());

    // 4) 고정 게시글 생성 권한 검증
    validatePinnedPermission(request.isPinned(), userIdentitySnapshot.getRole());

    // 5) 요청 이미지 키와 업로드 이미지 기준으로 사전 이미지 개수 검증
    PostImageFileSupport.validateImageCount(
        PostImageFileSupport.mergeRequestedImageKeys(request.getImageKeyList(), request.getImages()));

    // 6) 게시글 생성 실패 시 신규 업로드 파일을 정리하기 위한 기본 핸들 준비
    EnqueueFileCleanupCommand cleanupHandle = EnqueueFileCleanupCommand.empty(userSub);
    boolean fileTaskDone = false;

    try {
      // 7) 신규 업로드 이미지가 있으면 파일 도메인에 먼저 등록
      List<StoredFileRef> uploadedImages =
          registerUploadedImages(request, userSub, userIdentitySnapshot.getNickname());

      // 8) 파일 등록 작업 수행 여부 확인
      fileTaskDone = uploadedImages != null && !uploadedImages.isEmpty();

      // 9) 게시글 생성 실패 시 사용할 파일 정리 커맨드 생성
      cleanupHandle = PostImageFileSupport.toCleanupHandle(userSub, uploadedImages);

      // 10) 요청 이미지 키와 신규 업로드 이미지 키 병합
      List<String> imageKeyList =
          PostImageFileSupport.mergeImageKeys(request.getImageKeyList(), uploadedImages);

      // 11) 최종 이미지 개수 검증
      PostImageFileSupport.validateImageCount(imageKeyList);

      // 12) 대표 이미지 키 결정 및 유효성 검증
      String representativeImageKey =
          PostImageFileSupport.resolveRepresentativeImageKey(
              request.getRepresentativeImageKey(), imageKeyList);

      // 13) 게시글 생성 Command 생성 후 저장 처리
      Post post = commandService.create(
          CreatePostCommand.from(request, accessLevel).withImages(imageKeyList, representativeImageKey));

      // 14) 생성된 게시글을 응답 객체로 변환
      return CreatePostResponse.from(post);
    } catch (RuntimeException e) {
      // 15) 게시글 생성 실패 시 신규 업로드 파일 정리 작업 등록
      PostImageFileSupport.enqueueCleanupQuietly(fileOutboundPort, cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private List<StoredFileRef> registerUploadedImages(
      CreatePostRequest request, String userSub, String nickname) {
    // 1) 신규 업로드 이미지가 없으면 빈 목록 반환
    if (request.getImages() == null || request.getImages().isEmpty()) {
      return List.of();
    }

    // 2) 파일 도메인에 게시글 이미지 생성 요청
    return fileOutboundPort.createPostImageFiles(
        CreatePostImageFilesCommand.of(
            request.getImages(),
            userSub,
            nickname));
  }

  private static void validatePinnedPermission(boolean pinned, String role) {
    // 1) 고정 게시글 요청이 아니면 검증하지 않음
    if (!pinned) return;

    // 2) 사용자 역할 문자열 정규화
    String normalizedRole = role == null ? null : role.trim().toUpperCase();

    // 3) ROLE_ 접두사가 있으면 제거
    if (normalizedRole != null && normalizedRole.startsWith("ROLE_"))
      normalizedRole = normalizedRole.substring("ROLE_".length());

    // 4) 관리자 권한이 아니면 고정 게시글 생성/수정 불가
    if (!"ADMIN".equals(normalizedRole))
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
  }
}