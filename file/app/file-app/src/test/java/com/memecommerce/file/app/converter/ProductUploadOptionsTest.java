package com.memecommerce.file.app.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.domain.exception.FileCustomException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProductUploadOptionsTest {
  private final ObjectMapper json = new ObjectMapper();
  private final FileUploadWorkflowPayloadConverter converter =
      new FileUploadWorkflowPayloadConverter(json);

  @Test
  void preservesListsOfAnyLengthWhenBindingPresignedKeys() throws Exception {
    Map<String, Object> payload = payload();
    payload.put("color", Collections.nCopies(100, "BLACK"));
    payload.put("size", List.of("S", "M", "L"));
    payload.put("variants", List.of(Map.of("color", "BLACK", "size", "M", "quantity", 3)));
    var bound = json.readTree(bind(payload));
    assertEquals(100, bound.path("color").size());
    assertEquals(json.valueToTree(List.of("S", "M", "L")), bound.path("size"));
    assertEquals("public/image.png", bound.path("imageKeyList").get(0).asText());
  }

  @Test
  void rejectsInvalidScalarAndListEntriesBeforeOutboxIsCreated() {
    Map<String, Object> payload = payload();
    payload.put("color", " ");
    assertThrows(FileCustomException.class, () -> bind(payload));
    payload.put("color", List.of("BLACK", " "));
    assertThrows(FileCustomException.class, () -> bind(payload));
    payload.put("color", List.of("BLACK", 1));
    assertThrows(FileCustomException.class, () -> bind(payload));
  }

  private String bind(Map<String, Object> payload) throws Exception {
    return converter.bindActualObjectKeys(
        "PRODUCT_DRAFT_CREATE",
        json.writeValueAsString(payload),
        "sub",
        "pub",
        "owner",
        Map.of(
            "image-1",
            new FileUploadWorkflowPayloadConverter.PresignedObject(
                "public/image.png", "image/png", 100, "image.png")));
  }

  private static Map<String, Object> payload() {
    return new LinkedHashMap<>(
        Map.of(
            "imageClientFileIds",
            List.of("image-1"),
            "certificateClientFileIds",
            List.of(),
            "coverImageClientFileId",
            "image-1",
            "thumbnailClientFileId",
            "image-1"));
  }
}
