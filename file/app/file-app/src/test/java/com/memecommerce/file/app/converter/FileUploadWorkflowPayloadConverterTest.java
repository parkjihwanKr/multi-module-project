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
  void promotionFinalImageKeyIsBound() throws Exception {
    Map<String, Object> payload =
        bind(
            "PROMOTION_SUBMIT_FINAL_IMAGE",
            "{\"promotionId\":\"promotion-1\",\"promotionImageClientFileId\":\"file-1\"}");
    assertEquals("public/actual.png", nested(payload, "promotionImage").get("key"));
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
