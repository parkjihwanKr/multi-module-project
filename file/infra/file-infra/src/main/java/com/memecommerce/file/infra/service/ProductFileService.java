package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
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
public class ProductFileService {

  private static final long MAX_PRODUCT_CERT_BYTES = 10L * 1024 * 1024;
  private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
  private static final String PDF_MIME = "application/pdf";
  private static final String PRODUCT_CERT_TYPE = "product-cert";

  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileRepositoryV1 fileRepository;
  private final ObjectStoragePort objectStorage;
  private final String bucket;
  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  public EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command) {
    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub();
    final String nickname = command.getNickname();

    // 1) 생성된 fileId 수집
    List<String> createdSkList = new ArrayList<>();

    // 2) certificate 생성
    if (certificates != null && !certificates.isEmpty()) {
      List<StoredFileRef> certRefs =
          createProductCertificateFiles(
              CreateProductCertificateFilesCommand.of(
                  certificates, userSub, FileConstant.PRODUCT_CERT, nickname));

      for (StoredFileRef ref : certRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          createdSkList.add(ref.getFileId());
        }
      }
    }

    // 3) image 생성
    if (images != null && !images.isEmpty()) {
      List<StoredFileRef> imageRefs =
          createProductImageFiles(CreateProductImageFilesCommand.of(images, userSub, nickname));

      for (StoredFileRef ref : imageRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          createdSkList.add(ref.getFileId());
        }
      }
    }

    // 4) cleanup handle 반환
    if (createdSkList.isEmpty()) {
      return EnqueueProductFileCleanupCommand.of(userSub);
    }

    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, createdPkList, createdSkList);
  }

  public EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command) {
    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub();
    final String nickname = command.getNickname();

    // 2) 생성된 fileId 수집
    List<String> createdSkList = new ArrayList<>();

    // 3) certificate 교체
    if (certificates != null) {
      List<UploadFile> oldCerts = fileRepository.listByUserAndType(userSub, FileConstant.PRODUCT_CERT);

      List<String> oldCertKeys = oldCerts == null ? List.of()
          : oldCerts.stream()
              .map(UploadFile::getKey)
              .filter(key -> key != null && !key.isBlank())
              .distinct()
              .toList();

      if (!oldCertKeys.isEmpty()) {
        objectStorage.deleteAllBatch(bucket, oldCertKeys);
      }

      List<String> oldCertFileIds = oldCerts == null ? List.of()
          : oldCerts.stream()
              .map(UploadFile::getFileId)
              .filter(fileId -> fileId != null && !fileId.isBlank())
              .distinct()
              .toList();

      if (!oldCertFileIds.isEmpty()) {
        fileRepository.deleteAll(userSub, oldCertFileIds);
      }

      if (!certificates.isEmpty()) {
        List<StoredFileRef> newCertRefs =
            createProductCertificateFiles(
                CreateProductCertificateFilesCommand.of(certificates, userSub, FileConstant.PRODUCT_CERT, nickname));

        for (StoredFileRef ref : newCertRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 4) image 교체
    if (images != null) {
      List<UploadFile> oldImages = fileRepository.listByUserAndType(userSub, FileConstant.PRODUCT_IMAGE);

      List<String> oldImageKeys = oldImages == null ? List.of()
          : oldImages.stream()
              .map(UploadFile::getKey)
              .filter(key -> key != null && !key.isBlank())
              .distinct()
              .toList();

      if (!oldImageKeys.isEmpty()) {
        objectStorage.deleteAllBatch(bucket, oldImageKeys);
      }

      List<String> oldImageFileIds = oldImages == null ? List.of()
          : oldImages.stream()
              .map(UploadFile::getFileId)
              .filter(fileId -> fileId != null && !fileId.isBlank())
              .distinct()
              .toList();

      if (!oldImageFileIds.isEmpty()) {
        fileRepository.deleteAll(userSub, oldImageFileIds);
      }

      if (!images.isEmpty()) {
        List<StoredFileRef> newImageRefs =
            createProductImageFiles(CreateProductImageFilesCommand.of(images, userSub, nickname));

        for (StoredFileRef ref : newImageRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 5) cleanup handle 반환
    if (createdSkList.isEmpty()) {
      return EnqueueProductFileCleanupCommand.of(userSub);
    }

    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, createdPkList, createdSkList);
  }

  public List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command) {
    // 0) 필요 필드 상수화
    final List<S3ObjectMeta> fileMetaList = command.getFileMetaList();
    final String userSub = command.getUserSub();
    final String type = command.getType();
    final String pubId = command.getPubId();

    // 1) 타입 검증
    FileAssert.require(
        PRODUCT_CERT_TYPE.equals(type),
        "상품 증명(type=" + type + ")만 업로드 가능합니다.");

    // 2) PDF 파일 생성
    return createProductFiles(
        fileMetaList,
        userSub,
        pubId,
        PRODUCT_CERT_TYPE,
        MAX_PRODUCT_CERT_BYTES,
        contentType -> contentType != null && contentType.equalsIgnoreCase(PDF_MIME));
  }

  public List<StoredFileRef> createProductImageFiles(
      CreateProductImageFilesCommand command) {
    final List<S3ObjectMeta> fileMetaList = command.getFileMetaList();
    final String userSub = command.getUserSub();
    final String pubId = command.getPubId();

    // 1) 이미지 파일 생성
    return createProductFiles(
        fileMetaList, userSub, pubId, FileConstant.PRODUCT_IMAGE,
        MAX_IMAGE_BYTES, FileExts::isAllowedImageMime);
  }

  public void deleteProductFiles(DeleteProductFilesCommand command) {
    final String sub = command.getSub();
    final List<String> pkList = command.getPkList();
    final List<String> skList = command.getSkList();

    // 1) 입력 검증
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.require(pkList.size() == skList.size(), "요청하신 pk, sk의 개수가 맞지 않습니다.");
    FileAssert.require(!pkList.isEmpty() && !skList.isEmpty(), "요청하신 pk, sk가 없습니다");

    // 2) key 조회
    List<String> productFileKeys = fileRepository.findAllByPkAndSk(pkList, skList).stream()
        .map(UploadFile::getKey)
        .toList();

    // 3) S3 및 메타 삭제
    objectStorage.deleteAllBatch(bucket, productFileKeys);
    fileRepository.deleteAllByPkAndSk(pkList, skList);
  }

  public void enqueueProductFileCleanupOutbox(
      EnqueueProductFileCleanupCommand cleanupHandle) {

    // 1) cleanup outbox 적재
    fileCleanupOutboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            cleanupHandle.getUserSub(),
            cleanupHandle.getPkList(),
            cleanupHandle.getSkList(),
            Instant.now(clock)));
  }

  public void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command) {
    // 1) 필요 필드 상수화
    final String sub = command.getSub();
    final List<String> keyList = command.getKeyList();

    // 2) key 정규화
    List<String> cleaned = keyList.stream()
        .filter(key -> key != null && !key.isBlank())
        .map(String::trim)
        .distinct()
        .toList();

    FileAssert.require(!cleaned.isEmpty(), "삭제할 keyList가 비어있습니다.");

    // 3) 소유권 검증 가능한 메타 조회
    List<UploadFile> files = fileRepository.findAllByUserAndKeys(sub, cleaned);
    if (files == null || files.isEmpty()) {
      return;
    }

    // 4) 검증된 key 삭제
    List<String> verifiedKeys = files.stream()
        .map(UploadFile::getKey)
        .filter(key -> key != null && !key.isBlank())
        .distinct()
        .toList();

    if (!verifiedKeys.isEmpty()) {
      objectStorage.deleteAllBatch(bucket, verifiedKeys);
    }

    // 5) 메타 삭제
    List<String> fileIds = files.stream()
        .map(UploadFile::getFileId)
        .filter(Objects::nonNull)
        .distinct()
        .toList();

    if (!fileIds.isEmpty()) {
      fileRepository.deleteAll(sub, fileIds);
    }
  }

  private List<StoredFileRef> createProductFiles(
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String pub,
      String fixedType,
      long maxBytes,
      Predicate<String> mimeAllowed) {

    // 1) 입력 검증
    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonNull("fileMetaList", fileMetaList);
    FileAssert.require(!fileMetaList.isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // 2) 정규화
    List<S3ObjectMeta> cleaned = normalizeAndFilter(fileMetaList);
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 3) 정책 검증
    validatePolicy(cleaned, maxBytes, mimeAllowed);

    // 4) 메타 저장
    List<UploadFile> uploadFileList = toUploadFiles(userSub, pub, fixedType, cleaned);
    fileRepository.putAll(uploadFileList);

    // 5) 반환
    return fileFactory.fromStoredFileRefList(uploadFileList);
  }

  private static List<S3ObjectMeta> normalizeAndFilter(
      List<S3ObjectMeta> fileMetaList) {

    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(meta -> new S3ObjectMeta(
            trimToNull(meta.getKey()),
            trimToNull(meta.getContentType()),
            meta.getSize()))
        .filter(meta -> meta.getKey() != null && !meta.getKey().isBlank())
        .distinct()
        .toList();
  }

  private static void validatePolicy(
      List<S3ObjectMeta> metas,
      long maxBytes,
      Predicate<String> mimeAllowed) {

    for (S3ObjectMeta meta : metas) {
      FileAssert.require(
          meta.getSize() != null && meta.getSize() >= 0 && meta.getSize() <= maxBytes,
          "invalid size: " + meta.getSize());

      FileAssert.require(
          mimeAllowed.test(meta.getContentType()),
          "지원하지 않는 mime type : " + meta.getContentType());
    }
  }

  private List<UploadFile> toUploadFiles(
      String userSub,
      String pub,
      String type,
      List<S3ObjectMeta> metas) {

    Instant now = Instant.now(clock);
    List<UploadFile> uploadFileList = new ArrayList<>(metas.size());

    for (S3ObjectMeta meta : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());

      uploadFileList.add(
          fileFactory.from(
              userSub,
              fileId,
              meta.getKey(),
              pub,
              meta.getContentType(),
              meta.getSize(),
              now));
    }

    return uploadFileList;
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}