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
  void rejectsDuplicateOptionsWhenBindingPresignedKeys() throws Exception {
    Map<String, Object> payload = payload();
    payload.put("color", Collections.nCopies(100, "BLACK"));
    payload.put("size", List.of("S", "M", "L"));
    payload.put("variants", List.of(Map.of("color", "BLACK", "size", "M", "quantity", 3)));
    assertThrows(FileCustomException.class, () -> bind(payload));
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

  @Test
  void requiresVariantQuantitiesForMultipleOptions() {
    Map<String, Object> payload = payload();
    payload.put("color", List.of("BLACK", "GRAY", "BEIGE"));
    payload.put("size", List.of("S", "M", "L", "XL", "XXL"));
    payload.put("quantity", 10);

    FileCustomException exception = assertThrows(FileCustomException.class, () -> bind(payload));
    assertEquals("여러 상품 옵션에는 variants별 수량을 지정해야 합니다.", exception.getCause().getMessage());
  }

  @Test
  void bindsEverySelectedCombinationWithMatchingTotalQuantity() throws Exception {
    Map<String, Object> payload = payload();
    List<String> colors = List.of("BLACK", "GRAY", "BEIGE");
    List<String> sizes = List.of("S", "M", "L", "XL", "XXL");
    payload.put("color", colors);
    payload.put("size", sizes);
    payload.put("quantity", 10);
    payload.put("variants", colors.stream().flatMap(color -> sizes.stream().map(size ->
        Map.of("color", color, "size", size, "quantity",
            "BLACK".equals(color) && "S".equals(size) ? 4 :
                "GRAY".equals(color) && "M".equals(size) ? 6 : 0))).toList());

    var bound = json.readTree(bind(payload));
    assertEquals(15, bound.path("variants").size());
    assertEquals(10, bound.path("quantity").asLong());
    assertEquals("public/image.png", bound.path("coverImageKey").asText());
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
