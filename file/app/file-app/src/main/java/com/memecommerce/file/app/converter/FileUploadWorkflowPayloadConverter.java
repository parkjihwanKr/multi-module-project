package com.memecommerce.file.app.converter;

import com.memecommerce.file.domain.policy.EmojiArchiveUpload;

import com.memecommerce.common.contract.ContentTextAssert;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.types.ProductInventoryKey;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.product.port.export.usecase.command.ProductVariantStockCommand;
import com.memecommerce.product.port.export.usecase.command.ProductOptionSelection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Presign 단계에서 client file id를 서버가 발급한 실제 S3 key로 치환한다. */
public final class FileUploadWorkflowPayloadConverter {

  public record PresignedObject(
      String key, String contentType, long size, String originalFilename) {}

  private final ObjectMapper objectMapper;

  public FileUploadWorkflowPayloadConverter(ObjectMapper objectMapper) {
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
  }

  public void validateProductOptions(String workflowType, String workflowPayload) {
    if (!"PRODUCT_DRAFT_CREATE".equals(workflowType)) return;
    try {
      Map<String, Object> values = objectMapper.readValue(workflowPayload,
          new TypeReference<LinkedHashMap<String, Object>>() {});
      var options = ProductOptionSelection.of(text(values, "category"),
          optionCodes(values, "color"), optionCodes(values, "size"));
      ProductVariantStockCommand.fromPayload(values.get("variants"), options.getColors(), options.getSizes(),
          values.get("quantity") == null ? null : new java.math.BigDecimal(values.get("quantity").toString()).longValueExact());
    } catch (Exception invalid) {
      throw FileCustomException.invalidArgument("상품 업로드 옵션이 카테고리 정책과 일치하지 않습니다.", invalid);
    }
  }

  public String bindActualObjectKeys(
      String workflowType,
      String workflowPayload,
      String userSub,
      String pubId,
      String nickname,
      Map<String, PresignedObject> objectByClientFileId) {
    if (!"PRODUCT_DRAFT_CREATE".equals(workflowType)
        && !"EMOJI_DRAFT_CREATE".equals(workflowType)
        && !"ROLE_PROOF_FILES_REPLACE".equals(workflowType)
        && !"SUBMIT_MEME_EMOJI_PACK".equals(workflowType)
        && !"PROMOTION_SUBMIT_FINAL_IMAGE".equals(workflowType)) return workflowPayload;

    try {
      Map<String, Object> values =
          objectMapper.readValue(
              workflowPayload, new TypeReference<LinkedHashMap<String, Object>>() {});
      if ("PRODUCT_DRAFT_CREATE".equals(workflowType) || "EMOJI_DRAFT_CREATE".equals(workflowType)) {
        ContentTextAssert.requireTitle("이름", text(values, "name"));
        ContentTextAssert.requireDescription("설명", text(values, "description"));
      }
      values.put("userSub", userSub);
      values.put("pubId", pubId);
      values.put("nickname", nickname);
      if ("ROLE_PROOF_FILES_REPLACE".equals(workflowType)) {
        values.put("fileMetas", roleProofFileMetas(values, objectByClientFileId));
        return objectMapper.writeValueAsString(values);
      }
      if (("EMOJI_DRAFT_CREATE".equals(workflowType) || "SUBMIT_MEME_EMOJI_PACK".equals(workflowType))
          && (values.containsKey("archiveClientFileId") || objectByClientFileId.values().stream()
              .anyMatch(object -> EmojiArchiveUpload.isArchiveKey(object.key())))) {
        bindEmojiArchive(values, objectByClientFileId, workflowType);
        return objectMapper.writeValueAsString(values);
      }
      if ("EMOJI_DRAFT_CREATE".equals(workflowType)) {
        if (values.containsKey("coverImage")) {
          values.put("coverImage", emojiImage(values.get("coverImage"), objectByClientFileId));
        }
        values.put("images", emojiImages(values, objectByClientFileId));
        return objectMapper.writeValueAsString(values);
      }
      if ("SUBMIT_MEME_EMOJI_PACK".equals(workflowType)) {
        values.put("images", memeEmojiImages(values, objectByClientFileId));
        return objectMapper.writeValueAsString(values);
      }
      if ("PROMOTION_SUBMIT_FINAL_IMAGE".equals(workflowType)) {
        if (objectByClientFileId.size() != 2 || java.util.Objects.equals(
            values.get("promotionImageClientFileId"), values.get("mobilePromotionImageClientFileId"))) {
          throw FileCustomException.invalidArgument("페이지용·모바일용 프로모션 이미지 2개를 각각 선택해 주세요.");
        }
        values.put("promotionImage", promotionImage(values, objectByClientFileId, "promotionImageClientFileId"));
        values.put("mobilePromotionImage", promotionImage(values, objectByClientFileId, "mobilePromotionImageClientFileId"));
        return objectMapper.writeValueAsString(values);
      }
      var options = ProductOptionSelection.of(text(values, "category"),
          optionCodes(values, "color"), optionCodes(values, "size"));
      values.put("category", options.getCategory());
      values.put("color", options.getColors());
      values.put("size", options.getSizes());
      List<ProductVariantStockCommand> variants =
          ProductVariantStockCommand.fromPayload(
              values.get("variants"),
              optionCodes(values, "color"),
              optionCodes(values, "size"),
              values.get("quantity") == null
                  ? null
                  : new java.math.BigDecimal(values.get("quantity").toString()).longValueExact());
      values.put("variants", variants.stream().map(ProductVariantStockCommand::toPayload).toList());
      values.put("quantity", ProductVariantStockCommand.total(variants));
      values.put("imageKeyList", keys(values, "imageClientFileIds", objectByClientFileId));
      values.put(
          "certificateKeyList", keys(values, "certificateClientFileIds", objectByClientFileId));
      values.put("coverImageKey", key(values, "coverImageClientFileId", objectByClientFileId));
      values.put(
          "thumbnailProductImageKey", key(values, "thumbnailClientFileId", objectByClientFileId));
      values.put(
          "productFileMetas",
          objectByClientFileId.values().stream()
              .map(
                  object ->
                      Map.<String, Object>of(
                          "key",
                          object.key(),
                          "contentType",
                          object.contentType(),
                          "size",
                          object.size()))
              .toList());
      return objectMapper.writeValueAsString(values);
    } catch (Exception exception) {
      throw FileCustomException.invalidArgument(
          workflowType + " workflowPayload 변환에 실패했습니다.", exception);
    }
  }

  private static List<String> optionCodes(Map<String, Object> values, String field) {
    Object raw = values.get(field);
    if (raw == null) return List.of();
    if (raw instanceof String value) {
      if (value.isBlank()) throw FileCustomException.invalidArgument(field + "에는 빈 값을 입력할 수 없습니다.");
      return List.of(value);
    }
    if (!(raw instanceof List<?> entries)) {
      throw FileCustomException.invalidArgument(field + "는 문자열 리스트여야 합니다.");
    }
    return entries.stream()
        .map(
            entry -> {
              if (!(entry instanceof String value) || value.isBlank()) {
                throw FileCustomException.invalidArgument(field + "에는 빈 값이 없는 문자열만 입력할 수 있습니다.");
              }
              return value;
            })
        .toList();
  }

  private static List<String> keys(
      Map<String, Object> values, String field, Map<String, PresignedObject> objectByClientFileId) {
    Object value = values.get(field);
    if (!(value instanceof List<?> clientFileIds)) {
      throw FileCustomException.invalidArgument("PRODUCT_DRAFT_CREATE " + field + " is required");
    }
    return clientFileIds.stream()
        .map(String::valueOf)
        .map(clientFileId -> requiredKey(clientFileId, objectByClientFileId))
        .toList();
  }

  private static String key(
      Map<String, Object> values, String field, Map<String, PresignedObject> objectByClientFileId) {
    Object value = values.get(field);
    if (value == null || String.valueOf(value).isBlank()) {
      throw FileCustomException.invalidArgument("PRODUCT_DRAFT_CREATE " + field + " is required");
    }
    return requiredKey(String.valueOf(value), objectByClientFileId);
  }

  private static List<Map<String, Object>> roleProofFileMetas(
      Map<String, Object> values, Map<String, PresignedObject> objectByClientFileId) {
    Object value = values.get("proofClientFileIds");
    if (!(value instanceof List<?> clientFileIds) || clientFileIds.isEmpty()) {
      throw FileCustomException.invalidArgument(
          "ROLE_PROOF_FILES_REPLACE proofClientFileIds is required");
    }
    if (text(values, "role") == null || text(values, "role").isBlank()) {
      throw FileCustomException.invalidArgument("ROLE_PROOF_FILES_REPLACE role is required");
    }
    if (text(values, "message") == null || text(values, "message").isBlank()) {
      throw FileCustomException.invalidArgument("ROLE_PROOF_FILES_REPLACE message is required");
    }
    return clientFileIds.stream()
        .map(String::valueOf)
        .map(clientFileId -> requiredObject(clientFileId, objectByClientFileId))
        .map(
            object ->
                Map.<String, Object>of(
                    "key", object.key(),
                    "contentType", object.contentType(),
                    "size", object.size(),
                    "originalFilename", object.originalFilename()))
        .toList();
  }

  private static void bindEmojiArchive(
      Map<String, Object> values, Map<String, PresignedObject> objects, String workflowType) {
    PresignedObject archive = requiredObject(text(values, "archiveClientFileId"), objects);
    PresignedObject cover = requiredObject(text(values, "coverImageClientFileId"), objects);
    boolean meme = "SUBMIT_MEME_EMOJI_PACK".equals(workflowType);
    String memeId = text(values, "memeEmojiId");
    if (objects.size() != 2 || !EmojiArchiveUpload.isArchiveKey(archive.key())
        || !cover.key().startsWith("public/")
        || (meme && (memeId == null || memeId.isBlank() || !cover.key().startsWith("public/meme-emojis/" + memeId + "/")))) {
      throw FileCustomException.invalidArgument("대표 이미지와 ZIP 업로드 정보를 확인해 주세요.");
    }
    values.remove("archiveClientFileId");
    values.remove("coverImageClientFileId");
    values.remove("images");
    values.put("archiveKey", archive.key());
    values.put("coverImage", Map.of("fileKey", cover.key(), "mimeType", cover.contentType(),
        "size", cover.size(), "originalFilename", cover.originalFilename(), "isPrimary", true));
  }

  private static List<Map<String, Object>> emojiImages(
      Map<String, Object> values, Map<String, PresignedObject> objectByClientFileId) {
    Object value = values.get("images");
    if (!(value instanceof List<?> images) || images.isEmpty()) {
      throw FileCustomException.invalidArgument("EMOJI_DRAFT_CREATE images is required");
    }

    return images.stream().map(image -> emojiImage(image, objectByClientFileId)).toList();
  }

  private static Map<String, Object> emojiImage(
      Object image, Map<String, PresignedObject> objectByClientFileId) {
    if (!(image instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument("EMOJI_DRAFT_CREATE images is invalid");
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    raw.forEach((key, entryValue) -> normalized.put(String.valueOf(key), entryValue));
    String clientFileId = text(normalized, "clientFileId");
    if (clientFileId == null || clientFileId.isBlank()) {
      throw FileCustomException.invalidArgument(
          "EMOJI_DRAFT_CREATE images.clientFileId is required");
    }

    PresignedObject object = requiredObject(clientFileId, objectByClientFileId);
    normalized.remove("clientFileId");
    normalized.put("fileKey", object.key());
    normalized.put("mimeType", object.contentType());
    normalized.put("size", object.size());
    return Map.copyOf(normalized);
  }

  private static List<Map<String, Object>> memeEmojiImages(
      Map<String, Object> values, Map<String, PresignedObject> objectByClientFileId) {
    Object value = values.get("images");
    if (!(value instanceof List<?> images) || images.isEmpty()) {
      throw FileCustomException.invalidArgument("SUBMIT_MEME_EMOJI_PACK images is required");
    }

    return images.stream()
        .map(
            image -> {
              if (!(image instanceof Map<?, ?> raw)) {
                throw FileCustomException.invalidArgument(
                    "SUBMIT_MEME_EMOJI_PACK images is invalid");
              }
              Map<String, Object> normalized = new LinkedHashMap<>();
              raw.forEach((key, entryValue) -> normalized.put(String.valueOf(key), entryValue));
              String clientFileId = text(normalized, "clientFileId");
              if (clientFileId == null || clientFileId.isBlank()) {
                throw FileCustomException.invalidArgument(
                    "SUBMIT_MEME_EMOJI_PACK images.clientFileId is required");
              }
              PresignedObject object = requiredObject(clientFileId, objectByClientFileId);
              normalized.remove("clientFileId");
              normalized.put("fileKey", object.key());
              normalized.put("mimeType", object.contentType());
              normalized.put("size", object.size());
              normalized.put("originalFilename", object.originalFilename());
              return Map.copyOf(normalized);
            })
        .toList();
  }

  private static Map<String, Object> promotionImage(
      Map<String, Object> values, Map<String, PresignedObject> objectByClientFileId, String field) {
    String clientFileId = text(values, field);
    if (clientFileId == null || clientFileId.isBlank()) {
      throw FileCustomException.invalidArgument(
          "PROMOTION_SUBMIT_FINAL_IMAGE " + field + " is required");
    }
    PresignedObject object = requiredObject(clientFileId, objectByClientFileId);
    return Map.of(
        "key",
        object.key(),
        "contentType",
        object.contentType(),
        "size",
        object.size(),
        "originalFilename",
        object.originalFilename());
  }

  private static String requiredKey(
      String clientFileId, Map<String, PresignedObject> objectByClientFileId) {
    return requiredObject(clientFileId, objectByClientFileId).key();
  }

  private static PresignedObject requiredObject(
      String clientFileId, Map<String, PresignedObject> objectByClientFileId) {
    PresignedObject object = objectByClientFileId.get(clientFileId);
    if (object == null || object.key() == null || object.key().isBlank()) {
      throw FileCustomException.invalidArgument("Unknown clientFileId: " + clientFileId);
    }
    return object;
  }

  private static String text(Map<String, Object> values, String field) {
    Object value = values.get(field);
    return value == null ? null : String.valueOf(value);
  }
}
