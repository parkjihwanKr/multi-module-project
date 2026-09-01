package com.memecommerce.file.infra.export.validator;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.product.ReplaceProductFilesCommand;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class ProductFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public ProductFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public void validateCreateProductFiles(CreateProductFilesCommand command) {
    support.requireNotNull("CreateProductFilesCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("productId", command.getProductId());
    support.requireNonBlank("ownerPubId", command.getOwnerPubId());
  }

  public void validateReplaceProductFiles(ReplaceProductFilesCommand command) {
    support.requireNotNull("ReplaceProductFilesCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("nickname", command.getNickname());
  }

  public List<S3ObjectMeta> validateCreateProductCertificateFiles(
      CreateProductCertificateFilesCommand command,
      String privateBucket
  ) {
    support.requireNotNull("CreateProductCertificateFilesCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("pubId", command.getPubId());
    support.requireNonBlank("type", command.getType());

    validatePrivateBucket(command.getBucketName(), privateBucket);

    if (!FileConstant.PRODUCT_CERT.equals(command.getType())) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_META,
          "상품 증명(type=" + command.getType() + ")만 업로드 가능합니다.");
    }

    return normalizeAndValidateFileMetaList(
        command.getFileMetaList(),
        FileConstant.MAX_PRODUCT_CERT_BYTES,
        contentType -> contentType != null
            && contentType.equalsIgnoreCase(FileConstant.PDF_MIME_TYPE),
        "지원하지 않는 상품 증명 MIME 타입입니다.");
  }

  public List<S3ObjectMeta> validateCreateProductImageFiles(
      CreateProductImageFilesCommand command,
      String publicBucket
  ) {
    support.requireNotNull("CreateProductImageFilesCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("pubId", command.getPubId());

    validatePrivateBucket(command.getBucketName(), publicBucket);

    return normalizeAndValidateFileMetaList(
        command.getFileMetaList(),
        FileConstant.MAX_PRODUCT_IMAGE_BYTES,
        contentType -> {
          try {
            support.validateImageMimeType(contentType);
            return true;
          } catch (FileCustomException e) {
            return false;
          }
        },
        "지원하지 않는 상품 이미지 MIME 타입입니다.");
  }

  public void validateDeleteProductFiles(DeleteProductFilesCommand command) {
    support.requireNotNull("DeleteProductFilesCommand", command);

    support.requireNonBlank("sub", command.getSub());

    List<String> pkList = command.getPkList();
    List<String> skList = command.getSkList();

    if (pkList == null || skList == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          "pkList, skList는 필수입니다.");
    }

    if (pkList.isEmpty() || skList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "요청하신 pk, sk가 없습니다.");
    }

    if (pkList.size() != skList.size()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "요청하신 pk, sk의 개수가 맞지 않습니다.");
    }

    for (String pk : pkList) {
      support.requireNonBlank("pk", pk);
    }

    for (String sk : skList) {
      support.requireNonBlank("sk", sk);
    }
  }

  public void validateEnqueueProductFileCleanup(EnqueueProductFileCleanupCommand command) {
    support.requireNotNull("EnqueueProductFileCleanupCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());

    List<String> pkList = command.getPkList();
    List<String> skList = command.getSkList();

    if (pkList == null || skList == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          "pkList, skList는 필수입니다.");
    }

    if (pkList.isEmpty() || skList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 정리 대상 pk, sk 목록이 비어 있습니다.");
    }

    if (pkList.size() != skList.size()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 정리 대상 pk, sk 목록의 크기가 일치하지 않습니다.");
    }

    for (String pk : pkList) {
      support.requireNonBlank("pk", pk);
    }

    for (String sk : skList) {
      support.requireNonBlank("sk", sk);
    }
  }

  public List<String> validateDeleteOwnedProductFiles(DeleteOwnedProductFilesCommand command) {
    support.requireNotNull("DeleteOwnedProductFilesCommand", command);

    support.requireNonBlank("sub", command.getSub());

    List<String> keyList = support.normalizeKeyList(command.getKeyList());
    if (keyList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "삭제할 keyList가 비어있습니다.");
    }

    return keyList;
  }

  public List<S3ObjectMeta> normalizeAndValidateFileMetaList(
      List<S3ObjectMeta> fileMetaList,
      long maxBytes,
      Predicate<String> mimeAllowed,
      String unsupportedMimeMessage
  ) {
    if (fileMetaList == null || fileMetaList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "적어도 하나의 파일은 필요합니다.");
    }

    List<S3ObjectMeta> cleaned = normalizeFileMetaList(fileMetaList);

    if (cleaned.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어있습니다.");
    }

    validateFilePolicy(cleaned, maxBytes, mimeAllowed, unsupportedMimeMessage);

    return cleaned;
  }

  private List<S3ObjectMeta> normalizeFileMetaList(List<S3ObjectMeta> fileMetaList) {
    Map<String, S3ObjectMeta> deduplicated = new LinkedHashMap<>();

    for (S3ObjectMeta meta : fileMetaList) {
      if (meta == null) {
        continue;
      }

      String key = support.trimToNull(meta.getKey());
      if (key == null) {
        continue;
      }

      String contentType = support.trimToNull(meta.getContentType());

      deduplicated.putIfAbsent(
          key,
          new S3ObjectMeta(
              key,
              contentType,
              meta.getSize(),
              null));
    }

    return List.copyOf(new ArrayList<>(deduplicated.values()));
  }

  private void validateFilePolicy(
      List<S3ObjectMeta> metas,
      long maxBytes,
      Predicate<String> mimeAllowed,
      String unsupportedMimeMessage
  ) {
    for (S3ObjectMeta meta : metas) {
      support.validateImageSize(meta.getSize(), maxBytes);
      support.requireNonBlank("fileKey", meta.getKey());
      support.requireNonBlank("contentType", meta.getContentType());

      if (!mimeAllowed.test(meta.getContentType())) {
        throw new FileCustomException(
            FileExceptionCode.UNSUPPORTED_TYPE,
            unsupportedMimeMessage + " contentType=" + meta.getContentType());
      }
    }
  }

  private void validatePrivateBucket(String bucketName, String privateBucket) {
    String requiredBucketName = support.requireNonBlank("bucketName", bucketName);
    String requiredPrivateBucket = support.requireNonBlank("privateBucket", privateBucket);

    if (!requiredPrivateBucket.equals(requiredBucketName)) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_META,
          "상품 파일은 private bucket에만 저장할 수 있습니다.");
    }
  }

  private static FileCommandValidatorSupport requireSupport(FileCommandValidatorSupport support) {
    if (support == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          "FileCommandValidatorSupport는 필수입니다.");
    }

    return support;
  }
}
