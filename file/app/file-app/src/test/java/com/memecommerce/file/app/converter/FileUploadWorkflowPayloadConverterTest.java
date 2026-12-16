package com.memecommerce.file.app.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FileUploadWorkflowPayloadConverterTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final FileUploadWorkflowPayloadConverter converter =
      new FileUploadWorkflowPayloadConverter(JSON);
  private final Map<String, FileUploadWorkflowPayloadConverter.PresignedObject> objects =
      Map.of(
          "file-1",
          new FileUploadWorkflowPayloadConverter.PresignedObject(
              "public/actual.png", "image/png", 123L, "original.png"));

  @Test
  void productAndEmojiWorkflowsRejectInvalidContentBeforeCreatingUploadIntent() throws Exception {
    for (String type : java.util.List.of("PRODUCT_DRAFT_CREATE", "EMOJI_DRAFT_CREATE")) {
      for (var fields : java.util.List.of(
          Map.of("name", "bad<script>", "description", "정상 설명"),
          Map.of("name", "정상 이름", "description", "설명?"),
          Map.of("name", "정상 이름", "description", "씨-발"))) {
        String payload = JSON.writeValueAsString(fields);
        var error = org.junit.jupiter.api.Assertions.assertThrows(
            com.memecommerce.file.domain.exception.FileCustomException.class,
            () -> converter.bindActualObjectKeys(type, payload, "user", "pub", "owner", Map.of()));
        org.junit.jupiter.api.Assertions.assertInstanceOf(IllegalArgumentException.class, error.getCause());
        org.junit.jupiter.api.Assertions.assertTrue(error.getCause().getMessage().contains("사용할 수")
            || error.getCause().getMessage().contains("비속어"));
      }
    }
  }

  @Test
  void roleProofFileKeyIsBound() throws Exception {
    Map<String, Object> payload =
        bind(
            "ROLE_PROOF_FILES_REPLACE",
            "{\"role\":\"SELLER\",\"message\":\"proof\",\"proofClientFileIds\":[\"file-1\"]}");
    assertEquals("public/actual.png", nestedList(payload, "fileMetas").get("key"));
  }

  @Test
  void memeEmojiFinalImageKeyIsBound() throws Exception {
    Map<String, Object> payload =
        bind(
            "SUBMIT_MEME_EMOJI_PACK",
            "{\"memeEmojiId\":\"meme-1\",\"images\":[{\"clientFileId\":\"file-1\",\"isPrimary\":true}]}");
    Map<String, Object> image = nestedList(payload, "images");
    assertEquals("public/actual.png", image.get("fileKey"));
    assertEquals("original.png", image.get("originalFilename"));
    assertFalse(image.containsKey("clientFileId"));
  }

  @Test
  void archiveWorkflowsBindOnlyTheReservedCoverAndPrivateZip() throws Exception {
    String zipKey = "private/emoji-archives/pub/set.zip";
    for (String type : java.util.List.of("EMOJI_DRAFT_CREATE", "SUBMIT_MEME_EMOJI_PACK")) {
      String coverKey = "EMOJI_DRAFT_CREATE".equals(type) ? "public/users/pub/emojis/drafts/cover.png"
          : "public/meme-emojis/meme-1/cover.png";
      var uploads = Map.of(
          "cover", new FileUploadWorkflowPayloadConverter.PresignedObject(coverKey, "image/png", 20L, "cover.png"),
          "zip", new FileUploadWorkflowPayloadConverter.PresignedObject(zipKey, "application/zip", 100L, "set.zip"));
      String request = JSON.writeValueAsString(Map.of(
          "name", "test", "description", "test description", "memeEmojiId", "meme-1",
          "coverImageClientFileId", "cover", "archiveClientFileId", "zip"));
      var payload = JSON.readTree(converter.bindActualObjectKeys(type, request, "user", "pub", "owner", uploads));
      assertEquals(zipKey, payload.path("archiveKey").asText());
      assertEquals(coverKey, payload.path("coverImage").path("fileKey").asText());
      assertEquals(true, payload.path("coverImage").path("isPrimary").asBoolean());
      assertFalse(payload.has("images"));
    }
  }

  @Test
  void promotionBindsDesktopAndMobileToDifferentUploadedObjects() throws Exception {
    var pair = Map.of("desktop", new FileUploadWorkflowPayloadConverter.PresignedObject(
        "public/desktop.png", "image/png", 123L, "desktop.png"),
        "mobile", new FileUploadWorkflowPayloadConverter.PresignedObject(
        "public/mobile.webp", "image/webp", 456L, "mobile.webp"));
    var payload = JSON.readTree(converter.bindActualObjectKeys("PROMOTION_SUBMIT_FINAL_IMAGE",
        "{\"promotionId\":\"promotion-1\",\"promotionImageClientFileId\":\"desktop\",\"mobilePromotionImageClientFileId\":\"mobile\"}",
        "user-1", "pub-1", "owner", pair));
    assertEquals("public/desktop.png", payload.path("promotionImage").path("key").asText());
    assertEquals("public/mobile.webp", payload.path("mobilePromotionImage").path("key").asText());
    assertEquals(456L, payload.path("mobilePromotionImage").path("size").asLong());
    assertEquals("user-1", payload.path("userSub").asText());
  }

  @Test
  void promotionRejectsMissingMobileUnknownOrReusedFileIds() {
    for (String payload : java.util.List.of(
        "{\"promotionImageClientFileId\":\"file-1\"}",
        "{\"promotionImageClientFileId\":\"file-1\",\"mobilePromotionImageClientFileId\":\"file-1\"}",
        "{\"promotionImageClientFileId\":\"file-1\",\"mobilePromotionImageClientFileId\":\"unknown\"}")) {
      org.junit.jupiter.api.Assertions.assertThrows(
          com.memecommerce.file.domain.exception.FileCustomException.class,
          () -> converter.bindActualObjectKeys("PROMOTION_SUBMIT_FINAL_IMAGE", payload,
              "user", "pub", "owner", Map.of("file-1", objects.get("file-1"),
                  "file-2", new FileUploadWorkflowPayloadConverter.PresignedObject(
                      "public/mobile.png", "image/png", 1L, "mobile.png"))));
    }
  }

  @Test
  void uploadOnlyPayloadIsPreserved() throws Exception {
    String payload = "{\"note\":\"upload-only\"}";
    assertEquals(
        payload,
        converter.bindActualObjectKeys(
            "FILE_UPLOAD_ONLY", payload, "user-1", "pub-1", "owner", objects));
  }

  private Map<String, Object> bind(String type, String json) throws Exception {
    return JSON.readValue(
        converter.bindActualObjectKeys(type, json, "user-1", "pub-1", "owner", objects),
        new TypeReference<>() {});
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> nested(Map<String, Object> payload, String field) {
    return (Map<String, Object>) payload.get(field);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> nestedList(Map<String, Object> payload, String field) {
    return (Map<String, Object>) ((java.util.List<?>) payload.get(field)).get(0);
  }
}
