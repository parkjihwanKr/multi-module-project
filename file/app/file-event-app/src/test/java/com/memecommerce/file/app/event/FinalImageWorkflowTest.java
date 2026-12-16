package com.memecommerce.file.app.event;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.app.event.usecase.command.SubmitMemeEmojiFinalWorkflow;
import com.memecommerce.file.app.event.usecase.command.SubmitPromotionFinalImageWorkflow;
import com.memecommerce.file.domain.exception.FileCustomException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FinalImageWorkflowTest {
  @Test
  void memeEmojiImagesAreProtectedFromCallerMutation() {
    var image =
        SubmitMemeEmojiFinalWorkflow.Image.of(10, "image/png", "image-key", "image.png", true);
    var images = new ArrayList<>(List.of(image));
    var workflow = SubmitMemeEmojiFinalWorkflow.of("user", "pack", images);
    images.clear();
    assertEquals(List.of(image), workflow.getImages());
    assertThrows(UnsupportedOperationException.class, () -> workflow.getImages().clear());
    assertTrue(workflow.getImages().get(0).isPrimary());
  }

  @Test
  void promotionPayloadRetainsFinalImageAndOwnerFields() {
    var converter =
        new FileOutboxWorkflowPayloadConverter(
            new com.fasterxml.jackson.databind.ObjectMapper(), java.time.Clock.systemUTC());
    var workflow =
        converter.toSubmitPromotionFinalImageWorkflow(
            Map.of(
                "workflowPayload",
                Map.of(
                    "promotionId",
                    "promotion",
                    "userSub",
                    "user",
                    "pubId",
                    "pub",
                    "nickname",
                    "owner",
                    "promotionImage",
                    Map.of("key", "image-key", "contentType", "image/png", "size", 10))));
    assertEquals("promotion", workflow.getPromotionId());
    assertEquals("user", workflow.getUserSub());
    assertEquals("pub", workflow.getPubId());
    assertEquals("owner", workflow.getNickname());
    assertEquals("image-key", workflow.getImage().getKey());
    assertEquals(10, workflow.getImage().getSize());
  }

  @Test
  void promotionRejectsMissingImageAndNegativeImageSize() {
    assertThrows(
        FileCustomException.class,
        () -> SubmitPromotionFinalImageWorkflow.of("promotion", "user", "pub", "owner", null));
    assertThrows(
        FileCustomException.class,
        () -> new SubmitPromotionFinalImageWorkflow.PromotionImage("image-key", "image/png", -1));
  }

  @Test
  void requiredPayloadFieldsExposeFileValidationErrors() {
    var converter =
        new FileOutboxWorkflowPayloadConverter(
            new com.fasterxml.jackson.databind.ObjectMapper(), java.time.Clock.systemUTC());
    var fields =
        new java.util.LinkedHashMap<String, Object>(
            Map.of(
                "promotionId",
                "promotion",
                "userSub",
                "user",
                "pubId",
                "pub",
                "nickname",
                "owner"));
    fields.put("promotionImage", Map.of("key", "image-key", "contentType", "image/png"));
    var missingSize =
        assertThrows(
            FileCustomException.class,
            () -> converter.toSubmitPromotionFinalImageWorkflow(Map.of("workflowPayload", fields)));
    assertEquals(
        com.memecommerce.file.domain.exception.FileExceptionCode.INVALID_ARGUMENT,
        missingSize.getCode());
    assertInstanceOf(IllegalArgumentException.class, missingSize.getCause());
    fields.put(
        "promotionImage", Map.of("key", "image-key", "contentType", "image/png", "size", 1.5));
    assertThrows(
        FileCustomException.class,
        () -> converter.toSubmitPromotionFinalImageWorkflow(Map.of("workflowPayload", fields)));
    fields.put(
        "promotionImage", Map.of("key", "image-key", "contentType", "image/png", "size", 10));
    fields.put("promotionId", " ");
    assertThrows(
        FileCustomException.class,
        () -> converter.toSubmitPromotionFinalImageWorkflow(Map.of("workflowPayload", fields)));
  }

  @Test
  void memeEmojiPayloadUsesActualValuesAndSupportsLegacyUserAlias() {
    var converter =
        new FileOutboxWorkflowPayloadConverter(
            new com.fasterxml.jackson.databind.ObjectMapper(), java.time.Clock.systemUTC());
    var workflow =
        converter.toSubmitMemeEmojiFinalWorkflow(
            Map.of(
                "workflowPayload",
                Map.of(
                    "sub",
                    "illustrator-actual",
                    "memeEmojiId",
                    "pack-actual",
                    "images",
                    List.of(
                        Map.of(
                            "size",
                            10,
                            "mimeType",
                            "image/png",
                            "fileKey",
                            "image-key",
                            "originalFilename",
                            "image.png",
                            "isPrimary",
                            true)))));
    assertEquals("illustrator-actual", workflow.getUserSub());
    assertEquals("pack-actual", workflow.getMemeEmojiId());
    assertEquals("image-key", workflow.getImages().get(0).getFileKey());
    assertTrue(workflow.getImages().get(0).isPrimary());
  }
}
