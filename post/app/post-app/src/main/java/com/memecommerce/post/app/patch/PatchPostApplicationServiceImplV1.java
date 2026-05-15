package com.memecommerce.post.app.patch;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.post.ReplacePostImageFilesCommand;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.app.support.PostImageFileSupport;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.app.PatchPostApplicationServiceV1;
import com.memecommerce.post.port.service.PostCommandServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import com.memecommerce.post.port.usecase.response.PatchPostResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchPostApplicationServiceImplV1 implements PatchPostApplicationServiceV1 {
  private final PostQueryServiceV1 queryService;
  private final PostCommandServiceV1 commandService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public PatchPostResponse patch(PatchPostRequest request) {
    // 1) 수정 대상 게시글 조회
    Post before = queryService.get(request.getId());

    // 2) 요청 사용자 식별 정보 조회
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 3) 요청 accessLevel을 도메인 enum으로 변환
    PostAccessLevel nextAccessLevel = request.getAccessLevel() == null
        ? null
        : PostAccessLevel.from(request.getAccessLevel());

    // 4) 게시글 소유자 여부 확인
    boolean owner = safeEquals(before.getUserSub(), user.getSub());

    // 5) 게시글 수정 권한과 변경 가능 상태 검증
    policies.validatePatch(
        before.getAccessLevel(),
        user.getRole(),
        owner,
        nextAccessLevel,
        request.getPinned());

    // 6) 이미지 변경 요청을 해석하고 파일 교체 처리
    ImagePatchResult imagePatch = resolveImages(before, request, user);

    // 7) 게시글 수정 실패 시 신규 업로드 파일을 정리하기 위한 커맨드 생성
    EnqueueFileCleanupCommand cleanupHandle =
        PostImageFileSupport.toCleanupHandle(user.getSub(), imagePatch.created);

    // 8) 파일 교체 작업 수행 여부 확인
    boolean fileTaskDone = !imagePatch.created.isEmpty();

    try {
      // 9) 게시글 Patch Command 생성 후 수정 처리
      Post patched = commandService.patch(
          PatchPostCommand.from(
              request,
              nextAccessLevel,
              imagePatch.imageKeyList,
              imagePatch.representativeImageKey));

      // 10) 수정된 게시글을 응답 객체로 변환
      return PatchPostResponse.from(patched);
    } catch (RuntimeException e) {
      // 11) 게시글 수정 실패 시 신규 업로드 파일 정리 작업 등록
      PostImageFileSupport.enqueueCleanupQuietly(fileOutboundPort, cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  private ImagePatchResult resolveImages(
      Post before, PatchPostRequest request, UserIdentitySnapshot user) {
    // 1) 이미지 변경 요청이 없으면 이미지 필드는 수정하지 않음
    if (!request.hasImagePatch()) {
      return new ImagePatchResult(null, null, List.of());
    }

    // 2) 기존 게시글 이미지 키 목록 정규화
    List<String> beforeKeys = PostImageFileSupport.normalizeKeys(before.getImageKeyList());

    // 3) 요청에 유지할 imageKeyList가 명시되었는지 확인
    boolean explicitImageKeys = request.getImageKeyList() != null;

    // 4) 신규 업로드 이미지 요청 여부 확인
    boolean hasNewImages = request.getImages() != null && !request.getImages().isEmpty();

    // 5) 최종적으로 유지할 기존 이미지 키 목록 결정
    List<String> requestedKeys = explicitImageKeys
        ? PostImageFileSupport.normalizeKeys(request.getImageKeyList())
        : (hasNewImages ? List.of() : beforeKeys);

    // 6) 기존 이미지 중 유지 대상이 아닌 삭제 후보 키 추출
    List<String> deleteKeys = beforeKeys.stream()
        .filter(key -> !requestedKeys.contains(key))
        .toList();

    // 7) 삭제 후보와 신규 이미지를 파일 도메인에 전달해 교체 처리
    List<StoredFileRef> created = fileOutboundPort.replacePostImageFiles(
        ReplacePostImageFilesCommand.of(
            deleteKeys,
            request.getImages() == null ? List.of() : request.getImages(),
            user.getSub(),
            user.getNickname()));

    // 8) 유지 이미지 키와 신규 업로드 이미지 키 병합
    List<String> merged = PostImageFileSupport.mergeImageKeys(requestedKeys, created);

    // 9) 최종 이미지 개수 제한 검증
    PostImageFileSupport.validateImageCount(merged);

    // 10) 대표 이미지 키 결정 및 유효성 검증
    String representativeImageKey =
        PostImageFileSupport.resolveRepresentativeImageKey(
            request.getRepresentativeImageKey(), merged);

    // 11) 최종 이미지 Patch 결과 반환
    return new ImagePatchResult(merged, representativeImageKey, created);
  }

  private static boolean safeEquals(String left, String right) {
    // 1) null-safe 문자열 비교
    return left != null && left.equals(right);
  }

  private record ImagePatchResult(
      List<String> imageKeyList,
      String representativeImageKey,
      List<StoredFileRef> created) {
    private ImagePatchResult {
      // 1) 신규 생성 파일 목록을 불변 리스트로 보정
      created = created == null ? List.of() : List.copyOf(created);
    }
  }
}