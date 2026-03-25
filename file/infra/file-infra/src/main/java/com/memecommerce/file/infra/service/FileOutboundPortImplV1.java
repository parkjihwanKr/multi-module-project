package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.model.ProductFileCleanupHandle;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.query.CreateMemeImageQuery;
import com.memecommerce.file.port.usecase.command.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.command.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboundPortImplV1 implements FileOutboundPortV1 {

  private final Clock clock;

  private final FileFactory fileFactory;
  private final FileRepositoryV1 fileRepository;
  private final ObjectStoragePort objectStorage;
  // 버킷 공통화해도 되는지? : 코드용 버킷과 업로드용 버킷은 따로 있기에 괜찮음.
  private final String bucket;

  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  @Override
  public List<FileSnapshot> replaceRoleProof(
      String sub, List<S3ObjectMeta> s3ObjectMetas, String pubId, String ownerNickname) {

    // 0) 입력 검증
    FileAssert.requireNonBlank(FileConstant.SUB, sub);
    FileAssert.requireNonBlank(FileConstant.PUB_ID, pubId);
    FileAssert.requireNonNull(FileConstant.S3_OBJECT_METAS, s3ObjectMetas);

    // 1) 정규화(키 추출)
    List<String> newKeys = s3ObjectMetas.stream()
        .filter(m -> m != null && m.getKey() != null && !m.getKey().isBlank())
        .map(S3ObjectMeta::getKey)
        .distinct()
        .toList();
    FileAssert.require(!newKeys.isEmpty(), "role-doc fileKeys가 비어있습니다.");

    // 2) KeyStrategy 기반 prefix 검증 (presign 정책과 동일 강제)
    KeyStrategy ks = KeyStrategy.defaultFor(FileConstant.ROLE_DOC, null);
    String requiredPrefix = ks.prefixFor(pubId);

    for (String key : newKeys) {
      FileAssert.require(
          key.startsWith(requiredPrefix),
          "role-doc key prefix가 올바르지 않습니다. requiredPrefix=" + requiredPrefix + ", key=" + key
      );
    }

    // 3) 기존 메타 조회 (삭제는 나중에)
    List<UploadFile> oldFileList = fileRepository.listByUserAndType(sub, FileConstant.ROLE_DOC);

    List<String> oldKeys = (oldFileList == null) ? List.of()
        : oldFileList.stream()
            .map(UploadFile::getKey)
            .filter(k -> k != null && !k.isBlank())
            .distinct()
            .toList();

    List<String> oldIds = (oldFileList == null) ? List.of()
        : oldFileList.stream()
            .map(UploadFile::getFileId)
            .filter(id -> id != null && !id.isBlank())
            .distinct()
            .toList();

    // 4) 신규 메타 조립
    List<UploadFile> newItems = new ArrayList<>(newKeys.size());
    Instant now = Instant.now(clock);
    for (String key : newKeys) {
      String fileId = buildFileId(FileConstant.ROLE_DOC, now, UUID.randomUUID());
      newItems.add(fileFactory.from(sub, fileId, key, ownerNickname, now));
    }

    // 5) 신규 메타 저장 먼저 (create-then-delete)
    try {
      fileRepository.putAll(newItems);
    } catch (Exception e) {
      try {
        objectStorage.deleteAllBatch(bucket, newKeys);
      } catch (Exception ignore) {

      }
      throw e;
    }

    // 6) 이제 기존 삭제
    if (!oldKeys.isEmpty()) objectStorage.deleteAll(bucket, oldKeys);
    if (!oldIds.isEmpty()) fileRepository.deleteAll(sub, oldIds);

    // presign 기반이므로 서버가 putObject로 업로드하지 않는다.
    return FileSnapshot.ofList(newItems);
  }

  @Override
  public ProductFileCleanupHandle createProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname) {
    // 결과로 생성된 파일들의 fileId(SK) 수집
    List<String> skList = new ArrayList<>();

    // 1) certificates 처리
    if (certificates != null && !certificates.isEmpty()) {
      // 기존 createProductCert가 type 검증을 하고 있으니 그대로 재사용
      List<StoredFileRef> certRefs = createProductCert(
          certificates, userSub, FileConstant.PRODUCT_CERT, nickname);

      for (StoredFileRef ref : certRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          skList.add(ref.getFileId());
        }
      }
    }

    // 2) images 처리
    if (images != null && !images.isEmpty()) {
      List<StoredFileRef> imgRefs = createProductImage(images, userSub, nickname);

      for (StoredFileRef ref : imgRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          skList.add(ref.getFileId());
        }
      }
    }

    if (skList.isEmpty())
      return ProductFileCleanupHandle.of(userSub);

    List<String> pkList = Collections.nCopies(skList.size(), userSub);
    return ProductFileCleanupHandle.of(userSub, pkList, skList);
  }

  @Override
  public List<StoredFileRef> createProductCert(
      List<S3ObjectMeta> fileMetaList, String userSub, String type, String pub) {

    final String TYPE_CERT = "product-cert";
    FileAssert.require(
        TYPE_CERT.equals(type),
        "상품 증명(type=" + type + ")만 업로드 가능합니다.");

    // PDF만 허용, 10MB 제한
    return createProductFiles(
        fileMetaList, userSub, pub, TYPE_CERT, 10L * 1024 * 1024,
        ct -> ct != null && ct.equalsIgnoreCase("application/pdf"));
  }

  @Override
  public List<StoredFileRef> createProductImage(
      List<S3ObjectMeta> fileMetaList, String userSub, String pub) {

    // 이미지 MIME만 허용, 5MB 제한
    return createProductFiles(
        fileMetaList, userSub, pub, FileConstant.PRODUCT_IMAGE,
        5L * 1024 * 1024, FileExts::isAllowedImageMime);
  }

  @Override
  public void deleteProductFiles(
      String sub, List<String> pkList, List<String> skList) {

    FileAssert.requireNonBlank("sub", sub);
    FileAssert.require(
        pkList.size() == skList.size(),
        "요청하신 pk, sk의 개수가 맞지 않습니다.");
    FileAssert.require(
        !pkList.isEmpty() && !skList.isEmpty(),
        "요청하신 pk, sk가 없습니다");

    List<String> productFilesKeyList =
        fileRepository.findAllByPkAndSk(pkList, skList).stream()
            .map(UploadFile::getKey)
            .toList();

    objectStorage.deleteAllBatch(bucket, productFilesKeyList);
    fileRepository.deleteAllByPkAndSk(pkList, skList);
  }

  /**
   * 타입/용량/MIME 정책을 주입받아 공통 업로드 처리
   */
  private List<StoredFileRef> createProductFiles(
      List<S3ObjectMeta> fileMetaList, String userSub, String pub,
      String fixedType, long maxBytes, Predicate<String> mimeAllowed) {

    // 0) 공통 입력 검증
    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonNull("fileMetaList", fileMetaList);
    FileAssert.require(!fileMetaList.isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // 1) 정규화 + 기본 필터
    var cleaned = normalizeAndFilter(fileMetaList);
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 2) 정책 검증 (용량/MIME)
    validatePolicy(cleaned, maxBytes, mimeAllowed);

    // 3) 엔티티 변환 + 저장 + 반환
    var uploadFileList = toUploadFiles(userSub, pub, fixedType, cleaned);
    fileRepository.putAll(uploadFileList);
    return fileFactory.fromStoredFileRefList(uploadFileList);
  }

  /**
   * key/contentType trim, null 제거, 중복 제거
   */
  private static List<S3ObjectMeta> normalizeAndFilter(List<S3ObjectMeta> fileMetaList) {
    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(m -> new S3ObjectMeta(
            m.getKey() == null ? null : m.getKey().trim(),
            m.getContentType() == null ? null : m.getContentType().trim(),
            m.getSize()))
        .filter(m -> m.getKey() != null && !m.getKey().isBlank())
        .distinct()
        .toList();
  }

  /**
   * 사이즈/허용 MIME 검증
   */
  private static void validatePolicy(
      List<S3ObjectMeta> metas, long maxBytes, Predicate<String> mimeAllowed) {

    for (var fm : metas) {
      FileAssert.require(
          fm.getSize() != null && fm.getSize() >= 0 && fm.getSize() <= maxBytes,
          "invalid size: " + fm.getSize());

      FileAssert.require(
          mimeAllowed.test(fm.getContentType()),
          "지원하지 않는 mime type : " + fm.getContentType());
    }
  }

  /**
   * UploadFile 리스트로 변환
   */
  private List<UploadFile> toUploadFiles(
      String userSub, String pub, String type, List<S3ObjectMeta> metas) {

    Instant now = Instant.now(clock);
    List<UploadFile> list = new ArrayList<>(metas.size());
    for (var fm : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());
      list.add(
          fileFactory.from(
              userSub, fileId, fm.getKey(), pub,
              fm.getContentType(), fm.getSize(), now));
    }
    return list;
  }

  @Override
  public void enqueueCleanupForProductCreateFailed(
      ProductFileCleanupHandle cleanupHandle) {
    fileCleanupOutboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            cleanupHandle.getUserSub(), cleanupHandle.getPkList(),
            cleanupHandle.getSkList(), Instant.now()));
  }

  @Override
  public void deleteProductFilesByKeys(String sub, List<String> keyList) {
    // 0) 입력 검증/정규화
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.requireNonNull("keyList", keyList);
    FileAssert.require(!keyList.isEmpty(), "삭제할 keyList가 비어있습니다.");

    var cleaned = keyList.stream()
        .filter(k -> k != null && !k.isBlank())
        .map(String::trim)
        .distinct()
        .toList();
    FileAssert.require(!cleaned.isEmpty(), "삭제할 keyList가 비어있습니다.");

    // 1) sub + keyList로 UploadFile 메타 조회 (소유권 검증의 핵심)
    List<UploadFile> files = fileRepository.findAllByUserAndKeys(sub, cleaned);
    if (files == null || files.isEmpty()) {
      // 소유권 확인된 메타가 없으면, S3도 지우지 않는다(안전)
      return;
    }

    // 2) "검증된 key"만 S3 삭제
    List<String> verifiedKeys = files.stream()
        .map(UploadFile::getKey)
        .filter(k -> k != null && !k.isBlank())
        .distinct()
        .toList();

    if (!verifiedKeys.isEmpty()) {
      objectStorage.deleteAllBatch(bucket, verifiedKeys);
    }

    // 3) DDB 메타 삭제는 "존재하는 메타"만(fileId 기준)
    List<String> fileIds = files.stream()
        .map(UploadFile::getFileId)
        .filter(Objects::nonNull)
        .distinct()
        .toList();

    if (!fileIds.isEmpty()) {
      fileRepository.deleteAll(sub, fileIds);
    }
  }

  @Override
  public ProductFileCleanupHandle deleteAndCreateProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname) {

    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonBlank("nickname", nickname);

    // 반환용: "이번 호출로 새로 생성된 파일들"의 sk(fileId) 수집
    List<String> createdSkList = new ArrayList<>();

    // 1) certificates 교체 요청이면: 기존 cert 전부 삭제 후, 신규 생성
    if (certificates != null) {
      // 1-1) 기존 메타 조회 (userSub + type)
      List<UploadFile> oldCerts
          = fileRepository.listByUserAndType(userSub, FileConstant.PRODUCT_CERT);

      // 1-2) 기존 S3 키 수집 후 삭제
      List<String> oldCertKeys = oldCerts == null ? List.of()
          : oldCerts.stream()
              .map(UploadFile::getKey)
              .filter(k -> k != null && !k.isBlank())
              .distinct()
              .toList();

      if (!oldCertKeys.isEmpty()) {
        objectStorage.deleteAllBatch(bucket, oldCertKeys);
      }

      // 1-3) 기존 DDB 메타 삭제(fileId 기준)
      List<String> oldCertFileIds = oldCerts == null ? List.of()
          : oldCerts.stream()
              .map(UploadFile::getFileId)
              .filter(id -> id != null && !id.isBlank())
              .distinct()
              .toList();

      if (!oldCertFileIds.isEmpty()) {
        fileRepository.deleteAll(userSub, oldCertFileIds);
      }

      // 1-4) 신규 cert 생성 (빈 리스트면 "전부 삭제" 의미로 처리)
      if (!certificates.isEmpty()) {
        List<StoredFileRef> newCertRefs =
            createProductCert(certificates, userSub, FileConstant.PRODUCT_CERT, nickname);

        for (StoredFileRef ref : newCertRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 2) images 교체 요청이면: 기존 image 전부 삭제 후, 신규 생성
    if (images != null) {
      // 2-1) 기존 메타 조회 (userSub + type)
      List<UploadFile> oldImgs = fileRepository.listByUserAndType(userSub, FileConstant.PRODUCT_IMAGE);

      // 2-2) 기존 S3 키 수집 후 삭제
      List<String> oldImgKeys = oldImgs == null ? List.of()
          : oldImgs.stream()
              .map(UploadFile::getKey)
              .filter(k -> k != null && !k.isBlank())
              .distinct()
              .toList();

      if (!oldImgKeys.isEmpty()) {
        objectStorage.deleteAllBatch(bucket, oldImgKeys);
      }

      // 2-3) 기존 DDB 메타 삭제(fileId 기준)
      List<String> oldImgFileIds = oldImgs == null ? List.of()
          : oldImgs.stream()
              .map(UploadFile::getFileId)
              .filter(id -> id != null && !id.isBlank())
              .distinct()
              .toList();

      if (!oldImgFileIds.isEmpty()) {
        fileRepository.deleteAll(userSub, oldImgFileIds);
      }

      // 2-4) 신규 image 생성 (빈 리스트면 "전부 삭제" 의미)
      if (!images.isEmpty()) {
        List<StoredFileRef> newImgRefs =
            createProductImage(images, userSub, nickname);

        for (StoredFileRef ref : newImgRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 3) cleanup handle 구성
    // - 이번 작업에서 생성된 파일이 없으면, 최소 handle만 리턴(호출부에서 isEmpty로 판단)
    if (createdSkList.isEmpty()) {
      return ProductFileCleanupHandle.of(userSub);
    }

    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return ProductFileCleanupHandle.of(userSub, createdPkList, createdSkList);
  }

  @Override
  public List<FileSnapshot> createEmotionImage(CreateEmojiFileCommand request) {
    // 1) 공통 입력 검증
    FileAssert.requireNonNull("request", request);
    FileAssert.requireNonBlank("userSub", request.getUserSub());
    FileAssert.requireNonBlank("pubId", request.getPubId());
    FileAssert.requireNonNull("fileRequests", request.getFileRequests());
    FileAssert.require(!request.getFileRequests().isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // nickname 은 현재 v1 잔해/보류라고 했지만, 지금 request 필수값으로 들고 있으니 검증 유지
    FileAssert.requireNonBlank("nickname", request.getNickname());

    // 2) 정규화 + 기본 필터
    List<CreateEmojiFileItemCommand> cleaned = request.getFileRequests().stream()
        .filter(Objects::nonNull)
        .map(fileRequest -> CreateEmojiFileItemCommand.of(
            fileRequest.getSize(),
            fileRequest.getMimeType() == null ? null : fileRequest.getMimeType().trim(),
            fileRequest.getFileKey() == null ? null : fileRequest.getFileKey().trim(),
            fileRequest.getOriginalFilename() == null ? null : fileRequest.getOriginalFilename().trim()))
        .filter(fileRequest -> fileRequest.getFileKey() != null && !fileRequest.getFileKey().isBlank())
        .distinct()
        .toList();

    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 3) 정책 검증
    // - presign 이후 업로드된 public 이미지라고 가정
    // - emoji 전용 정책이 아직 없으므로 image mime + 5MB 제한으로 처리
    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      FileAssert.require(
          fileRequest.getSize() > 0 && fileRequest.getSize() <= 5L * 1024 * 1024,
          "invalid size: " + fileRequest.getSize());

      FileAssert.require(
          FileExts.isAllowedImageMime(fileRequest.getMimeType()),
          "지원하지 않는 mime type : " + fileRequest.getMimeType());
    }

    // 4) key prefix 검증
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileConstant.EMOJI_DRAFT_IMAGE, null);
    String requiredPrefix = keyStrategy.prefixFor(request.getPubId());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      FileAssert.require(
          fileRequest.getFileKey().startsWith(requiredPrefix),
          "emoji image key prefix가 올바르지 않습니다. requiredPrefix="
              + requiredPrefix
              + ", key="
              + fileRequest.getFileKey());
    }

    // 5) 엔티티 생성
    Instant now = Instant.now(clock);
    List<UploadFile> uploadFileList = new ArrayList<>(cleaned.size());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.POST_ASSET, now, UUID.randomUUID());

      uploadFileList.add(
          fileFactory.from(
              request.getUserSub(),
              fileId,
              fileRequest.getFileKey(),
              request.getNickname(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    // 6) 메타 저장
    // presign 기반이므로 서버가 S3 putObject 를 다시 수행하지 않는다.
    fileRepository.putAll(uploadFileList);

    // 7) 스냅샷 반환
    return FileSnapshot.ofList(uploadFileList);
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // UTC 고정폭 포맷(사전식 정렬 안전) — ISO_INSTANT 또는 epoch_ms 사용
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }

  @Override
  public List<FileSnapshot> createMemeImageList(CreateMemeImageQuery query) {
    return List.of();
  }
}
