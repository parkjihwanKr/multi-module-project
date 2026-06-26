package com.memecommerce.post.app.patch;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.post.ReplacePostImageFilesCommand;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.app.support.PostImageFileSupport;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.app.PatchPostApplicationServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.service.PostTxnServiceV1;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.request.PatchPostImageRequest;
import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import com.memecommerce.post.port.usecase.response.PatchPostImageResponse;
import com.memecommerce.post.port.usecase.response.PatchPostResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchPostApplicationServiceImplV1 implements PatchPostApplicationServiceV1 {
  private final PostQueryServiceV1 queryService;
  private final PostTxnServiceV1 txnService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public PatchPostResponse patch(PatchPostRequest request) {
    // 1) 수정 대상 게시글 조회
    Post before = queryService.get(request.getId());

    // 2) 요청 사용자 식별 정보 조회
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 3) 요청 접근 레벨을 도메인 enum으로 변환
    PostAccessLevel nextAccessLevel = request.getAccessLevel() == null
        ? null
        : PostAccessLevel.from(request.getAccessLevel());

    // 4) 게시글 소유자 여부 확인
    boolean owner = safeEquals(before.getUserSub(), user.getSub());

    // 5) 게시글 수정 권한과 접근 레벨 변경 가능 여부 검증
    policies.validatePatch(
        before.getAccessLevel(),
        user.getRole(),
        owner,
        nextAccessLevel,
        request.getPinned());

    // 6) 이미지 변경 요청을 해석하고 신규 파일 생성/삭제 대상 계산
    PatchImageResult imagePatch = resolveImages(before, PatchImageInput.from(request), user);

    // 7) 게시글 수정 실패 시 신규 생성 파일을 정리하기 위한 커맨드 생성
    EnqueueFileCleanupCommand cleanupHandle =
        PostImageFileSupport.toCleanupHandle(user.getSub(), imagePatch.created);

    // 8) 신규 파일 생성 작업 수행 여부 확인
    boolean fileTaskDone = !imagePatch.created.isEmpty();

    try {
      // 9) 게시글 Patch Command 생성 후 수정 처리
      Post patched = txnService.patch(
          PatchPostCommand.from(
              request,
              nextAccessLevel,
              imagePatch.imageKeyList,
              imagePatch.representativeImageKey));

      // 10) 게시글 수정 성공 후 교체 대상 기존 이미지 파일 삭제
      deleteReplacedFilesQuietly(imagePatch.deleteKeys, user);

      // 11) 수정된 게시글을 응답 객체로 변환
      return PatchPostResponse.from(patched);
    } catch (RuntimeException e) {
      // 12) 게시글 수정 실패 시 신규 생성 파일 정리 작업 등록
      PostImageFileSupport.enqueueCleanupQuietly(fileOutboundPort, cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  @Override
  public PatchPostImageResponse patchImage(PatchPostImageRequest request) {
    // 1) 이미지 수정 대상 게시글 조회
    Post before = queryService.get(request.getId());

    // 2) 요청 사용자 식별 정보 조회
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 3) 게시글 소유자 여부 확인
    boolean owner = safeEquals(before.getUserSub(), user.getSub());

    // 4) 이미지 수정 권한 검증
    policies.validatePatch(before.getAccessLevel(), user.getRole(), owner, null, null);

    // 5) 이미지 변경 요청을 해석하고 신규 파일 생성/삭제 대상 계산
    PatchImageResult imagePatch = resolveImages(before, PatchImageInput.from(request), user);

    // 6) 게시글 이미지 수정 실패 시 신규 생성 파일을 정리하기 위한 커맨드 생성
    EnqueueFileCleanupCommand cleanupHandle =
        PostImageFileSupport.toCleanupHandle(user.getSub(), imagePatch.created);

    // 7) 신규 파일 생성 작업 수행 여부 확인
    boolean fileTaskDone = !imagePatch.created.isEmpty();

    try {
      // 8) 이미지 Patch Command 생성 후 수정 처리
      Post patched = txnService.patch(
          PatchPostCommand.from(
              request,
              imagePatch.imageKeyList,
              imagePatch.representativeImageKey));

      // 9) 게시글 이미지 수정 성공 후 교체 대상 기존 이미지 파일 삭제
      deleteReplacedFilesQuietly(imagePatch.deleteKeys, user);

      // 10) 수정된 게시글 이미지를 응답 객체로 변환
      return PatchPostImageResponse.from(patched);
    } catch (RuntimeException e) {
      // 11) 게시글 이미지 수정 실패 시 신규 생성 파일 정리 작업 등록
      PostImageFileSupport.enqueueCleanupQuietly(fileOutboundPort, cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private PatchImageResult resolveImages(
      Post before, PatchImageInput input, UserIdentitySnapshot user) {
    // 1) 이미지 변경 요청이 없으면 이미지 필드는 수정하지 않음
    if (!input.hasImagePatch()) {
      return new PatchImageResult(null, null, List.of(), List.of());
    }

    // 2) 기존 게시글 이미지 키 목록 정규화
    List<String> beforeKeys = PostImageFileSupport.normalizeKeys(before.getImageKeyList());

    // 3) 요청에 유지할 이미지 키 목록이 명시되었는지 확인
    boolean explicitImageKeys = input.imageKeyList() != null;

    // 4) 신규 업로드 이미지 요청 여부 확인
    boolean hasNewImages = input.images() != null && !input.images().isEmpty();

    // 5) 최종적으로 유지할 기존 이미지 키 목록 결정
    List<String> requestedKeys = explicitImageKeys
        ? PostImageFileSupport.normalizeKeys(input.imageKeyList())
        : (hasNewImages ? List.of() : beforeKeys);

    // 6) 요청한 유지 이미지 키가 기존 게시글 이미지에 포함되는지 검증
    PostImageFileSupport.validateRetainedKeys(requestedKeys, beforeKeys);

    // 7) 기존 이미지 중 유지 대상이 아닌 삭제 후보 키 추출
    List<String> deleteKeys = beforeKeys.stream()
        .filter(key -> !requestedKeys.contains(key))
        .toList();

    // 8) 신규 업로드 이미지가 있으면 파일 도메인에 먼저 생성
    List<StoredFileRef> created = createFilesIfNeeded(input, user);

    // 9) 유지 이미지 키와 신규 생성 이미지 키 병합
    List<String> merged = PostImageFileSupport.mergeImageKeys(requestedKeys, created);

    // 10) 최종 이미지 개수 제한 검증
    PostImageFileSupport.validateImageCount(merged);

    // 11) 대표 이미지 키 결정 및 유효성 검증
    String representativeImageKey =
        PostImageFileSupport.resolveRepresentativeImageKey(
            input.representativeImageKey(), merged);

    // 12) 최종 이미지 Patch 결과 반환
    return new PatchImageResult(merged, representativeImageKey, created, deleteKeys);
  }

  private List<StoredFileRef> createFilesIfNeeded(
      PatchImageInput input, UserIdentitySnapshot user) {
    // 1) 신규 업로드 이미지 요청을 빈 목록으로 보정
    List<S3ObjectMeta> images = input.images() == null ? List.of() : input.images();

    // 2) 신규 업로드 이미지가 없으면 파일 생성 없이 빈 목록 반환
    if (images.isEmpty()) {
      return List.of();
    }

    // 3) 파일 도메인에 게시글 이미지 생성 요청
    return fileOutboundPort.createPostImageFiles(
        CreatePostImageFilesCommand.of(
            images,
            user.getSub(),
            user.getNickname()));
  }

  private void deleteReplacedFilesQuietly(List<String> deleteKeys, UserIdentitySnapshot user) {
    // 1) 삭제 대상 기존 이미지가 없으면 종료
    if (deleteKeys == null || deleteKeys.isEmpty()) {
      return;
    }

    try {
      // 2) 게시글 수정 성공 후 더 이상 사용하지 않는 기존 이미지 삭제 요청
      fileOutboundPort.replacePostImageFiles(
          ReplacePostImageFilesCommand.of(
              deleteKeys,
              List.of(),
              user.getSub(),
              user.getNickname()));
    } catch (RuntimeException ignore) {
      // 3) 게시글 수정 성공 흐름을 유지하기 위해 기존 이미지 삭제 실패는 무시
    }
  }

  private static boolean safeEquals(String left, String right) {
    // 1) null-safe 문자열 비교
    return left != null && left.equals(right);
  }

  private record PatchImageInput(
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey,
      boolean hasImagePatch) {

    private static PatchImageInput from(PatchPostRequest request) {
      // 1) 일반 게시글 수정 요청에서 이미지 수정 입력값 추출
      return new PatchImageInput(
          request.getImageKeyList(),
          request.getImages(),
          request.getRepresentativeImageKey(),
          request.hasImagePatch());
    }

    private static PatchImageInput from(PatchPostImageRequest request) {
      // 1) 이미지 전용 수정 요청에서 이미지 수정 입력값 추출
      return new PatchImageInput(
          request.getImageKeyList(),
          request.getImages(),
          request.getRepresentativeImageKey(),
          request.hasImagePatch());
    }
  }

  private record PatchImageResult(
      List<String> imageKeyList,
      String representativeImageKey,
      List<StoredFileRef> created,
      List<String> deleteKeys) {
    private PatchImageResult {
      // 1) 신규 생성 파일 목록을 불변 리스트로 보정
      created = created == null ? List.of() : List.copyOf(created);

      // 2) 삭제 대상 기존 이미지 키 목록을 불변 리스트로 보정
      deleteKeys = deleteKeys == null ? List.of() : List.copyOf(deleteKeys);
    }
  }
}
