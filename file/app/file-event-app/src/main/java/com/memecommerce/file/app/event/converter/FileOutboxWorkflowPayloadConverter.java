package com.memecommerce.file.app.event.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.port.export.constant.CommerceCatalogPayloadFields;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.ProductInventoryKey;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.emoji.port.export.constant.EmojiDraftPayloadFields;
import com.memecommerce.file.app.event.usecase.command.CreateEmojiDraftWorkflow;
import com.memecommerce.file.app.event.usecase.command.SubmitMemeEmojiFinalWorkflow;
import com.memecommerce.file.app.event.usecase.command.SubmitPromotionFinalImageWorkflow;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.port.event.usecase.command.CreateProductDraftFilesEventCommand;
import com.memecommerce.memeemoji.port.export.constant.MemeEmojiFinalPayloadFields;
import com.memecommerce.product.port.export.constant.ProductDraftPayloadFields;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.export.usecase.command.ProductVariantStockCommand;
import com.memecommerce.product.port.export.usecase.command.ProductOptionSelection;
import com.memecommerce.promotion.port.export.constant.PromotionFinalImagePayloadFields;
import com.memecommerce.user.port.export.constant.UserWorkflowPayloadFields;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** FileOutbox workflow payload를 app 계층의 event별 입력으로 정규화한다. */
public final class FileOutboxWorkflowPayloadConverter {

  private static final String WORKFLOW_PAYLOAD = "workflowPayload";
  private final ObjectMapper objectMapper;
  private final Clock clock;

  public FileOutboxWorkflowPayloadConverter(ObjectMapper objectMapper, Clock clock) {
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public Map<String, Object> normalize(String eventType, Map<String, Object> payload) {
    Map<String, Object> normalized = new LinkedHashMap<>();
    if (payload != null) normalized.putAll(payload);
    if (!"PRODUCT_DRAFT_CREATE".equals(eventType)
        && !"EMOJI_DRAFT_CREATE".equals(eventType)
        && !"ROLE_PROOF_FILES_REPLACE".equals(eventType)
        && !"SUBMIT_MEME_EMOJI_PACK".equals(eventType)
        && !"PROMOTION_SUBMIT_FINAL_IMAGE".equals(eventType)) return Map.copyOf(normalized);

    Object raw = normalized.get(WORKFLOW_PAYLOAD);
    if (!(raw instanceof String json) || json.isBlank()) {
      throw FileCustomException.invalidArgument(eventType + " workflowPayload is required");
    }
    try {
      normalized.put(
          WORKFLOW_PAYLOAD,
          objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {}));
      return Map.copyOf(normalized);
    } catch (Exception exception) {
      throw FileCustomException.invalidArgument(
          eventType + " workflowPayload is invalid", exception);
    }
  }

  public CreateProductDraftCommand toCreateProductDraftCommand(Map<String, Object> payload) {
    Object workflowPayload = payload == null ? null : payload.get(WORKFLOW_PAYLOAD);
    if (!(workflowPayload instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument("PRODUCT_DRAFT_CREATE workflowPayload is required");
    }
    Map<String, Object> values = new LinkedHashMap<>();
    raw.forEach((key, value) -> values.put(String.valueOf(key), value));
    String productId =
        requiredText(values, ProductDraftPayloadFields.PRODUCT_ID, ProductDraftPayloadFields.ID);
    if (productId.contains("#"))
      throw FileCustomException.invalidArgument("상품 ID에는 #을 사용할 수 없습니다.");
    String userSub = requiredText(values, UserWorkflowPayloadFields.USER_SUB);
    String ownerNickname = requiredText(values, UserWorkflowPayloadFields.NICKNAME);
    String name = requiredText(values, ProductDraftPayloadFields.NAME);
    BigDecimal price = requiredDecimal(values, ProductDraftPayloadFields.PRICE);
    Instant saleStartAt = requiredInstant(values, ProductDraftPayloadFields.SALE_START_AT);
    Instant saleEndAt = requiredInstant(values, ProductDraftPayloadFields.SALE_END_AT);
    validated(() -> ValidationAssert.requireNonNegative(ProductDraftPayloadFields.PRICE, price));
    validated(
        () -> {
          ValidationAssert.validateSalePeriod(saleStartAt, saleEndAt);
          return saleEndAt;
        });
    var options = ProductOptionSelection.of(text(values, ProductDraftPayloadFields.CATEGORY),
        optionCodes(values, ProductDraftPayloadFields.COLOR), optionCodes(values, ProductDraftPayloadFields.SIZE));
    values.put(ProductDraftPayloadFields.CATEGORY, options.getCategory());
    values.put(ProductDraftPayloadFields.COLOR, options.getColors());
    values.put(ProductDraftPayloadFields.SIZE, options.getSizes());
    List<ProductVariantStockCommand> variants =
        ProductVariantStockCommand.fromPayload(
            values.get(ProductDraftPayloadFields.VARIANTS),
            optionCodes(values, ProductDraftPayloadFields.COLOR),
            optionCodes(values, ProductDraftPayloadFields.SIZE),
            values.get(ProductDraftPayloadFields.QUANTITY) == null
                ? null
                : requiredLong(values, ProductDraftPayloadFields.QUANTITY));
    return CreateProductDraftCommand.builder()
        .id(productId)
        .userSub(userSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(text(values, ProductDraftPayloadFields.DESCRIPTION))
        .variants(variants)
        .quantity(ProductVariantStockCommand.total(variants))
        .price(price)
        .category(text(values, ProductDraftPayloadFields.CATEGORY))
        .color(
            optionCodes(values, ProductDraftPayloadFields.COLOR).stream()
                .map(ProductInventoryKey::option)
                .toList())
        .size(
            optionCodes(values, ProductDraftPayloadFields.SIZE).stream()
                .map(ProductVariantStockCommand::sizeCode)
                .toList())
        .tags(textList(values, ProductDraftPayloadFields.TAGS))
        .coverImageKey(text(values, ProductDraftPayloadFields.COVER_IMAGE_KEY))
        .thumbnailProductImageKey(
            text(values, ProductDraftPayloadFields.THUMBNAIL_PRODUCT_IMAGE_KEY))
        .imageKeyList(textList(values, ProductDraftPayloadFields.IMAGE_KEY_LIST))
        .certificateKeyList(textList(values, ProductDraftPayloadFields.CERTIFICATE_KEY_LIST))
        .certificateVisible(
            booleanValue(
                values,
                ProductDraftPayloadFields.CERTIFICATE_VISIBLE,
                ProductDraftPayloadFields.IS_CERTIFICATE_VISIBLE))
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .commerceCatalogOutboxId(generateId())
        .commerceCatalogEventType("CREATED")
        .commerceCatalogPayloadJson(
            catalogPayloadJson(
                values,
                productId,
                userSub,
                ownerNickname,
                name,
                price,
                saleStartAt,
                saleEndAt))
        .build();
  }

  public String failedProductId(String workflowPayload) {
    if (workflowPayload == null || workflowPayload.isBlank()) return null;
    try {
      Map<String, Object> values =
          objectMapper.readValue(workflowPayload, new TypeReference<Map<String, Object>>() {});
      if (values == null) return null;
      Object id =
          values.containsKey(ProductDraftPayloadFields.PRODUCT_ID)
              ? values.get(ProductDraftPayloadFields.PRODUCT_ID)
              : values.get(ProductDraftPayloadFields.ID);
      if (id == null) return null;
      if (!(id instanceof String productId) || productId.isBlank() || productId.contains("#"))
        return null;
      return productId;
    } catch (JsonProcessingException exception) {
      // 파싱 불가 요청은 상품·재고 생성에 도달하지 못하므로 파일만 정리한다.
      return null;
    }
  }

  public CreateProductDraftFilesEventCommand toCreateProductDraftFilesEventCommand(
      Map<String, Object> payload) {
    Map<String, Object> values = workflowValues(payload, "PRODUCT_DRAFT_CREATE");
    Map<String, Map<String, Object>> metadataByKey = new LinkedHashMap<>();
    if (values.get("productFileMetas") instanceof List<?> metadata) {
      for (Object entry : metadata) {
        if (entry instanceof Map<?, ?> raw) {
          Map<String, Object> item = new LinkedHashMap<>();
          raw.forEach((key, value) -> item.put(String.valueOf(key), value));
          metadataByKey.put(requiredText(item, "key"), item);
        }
      }
    }
    List<CreateProductDraftFilesEventCommand.Item> files = new ArrayList<>();
    for (String key : textList(values, ProductDraftPayloadFields.IMAGE_KEY_LIST)) {
      files.add(productFileItem(key, metadataByKey.get(key), false));
    }
    for (String key : textList(values, ProductDraftPayloadFields.CERTIFICATE_KEY_LIST)) {
      files.add(productFileItem(key, metadataByKey.get(key), true));
    }
    return new CreateProductDraftFilesEventCommand(
        requiredText(values, UserWorkflowPayloadFields.USER_SUB),
        requiredText(values, UserWorkflowPayloadFields.PUB_ID),
        requiredText(values, UserWorkflowPayloadFields.NICKNAME),
        requiredText(values, ProductDraftPayloadFields.PRODUCT_ID, ProductDraftPayloadFields.ID),
        files);
  }

  private static List<String> optionCodes(Map<String, Object> values, String field) {
    Object raw = values.get(field);
    if (raw == null) return List.of();
    // 기존 큐에 남은 단일 값 이벤트도 소비한다.
    List<?> entries =
        raw instanceof String value ? List.of(value) : raw instanceof List<?> list ? list : null;
    if (entries == null) throw FileCustomException.invalidArgument(field + "는 문자열 리스트여야 합니다.");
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

  private static CreateProductDraftFilesEventCommand.Item productFileItem(
      String key, Map<String, Object> metadata, boolean certificate) {
    return new CreateProductDraftFilesEventCommand.Item(
        key,
        metadata == null ? null : text(metadata, "contentType"),
        metadata == null ? null : longValue(metadata, "size"),
        certificate);
  }

  private String catalogPayloadJson(
      Map<String, Object> values,
      String productId,
      String userSub,
      String ownerNickname,
      String name,
      BigDecimal price,
      Instant saleStartAt,
      Instant saleEndAt) {
    Map<String, Object> catalog = new LinkedHashMap<>();
    catalog.put(CommerceCatalogPayloadFields.ID, productId);
    catalog.put(CommerceCatalogPayloadFields.NAME, name);
    catalog.put(
        CommerceCatalogPayloadFields.DESCRIPTION,
        text(values, ProductDraftPayloadFields.DESCRIPTION));
    catalog.put(CommerceCatalogPayloadFields.PRICE, price.toPlainString());
    catalog.put(
        CommerceCatalogPayloadFields.CATEGORY, text(values, ProductDraftPayloadFields.CATEGORY));
    catalog.put(
        CommerceCatalogPayloadFields.COLOR,
        optionCodes(values, ProductDraftPayloadFields.COLOR).stream()
            .map(ProductInventoryKey::option)
            .toList());
    catalog.put(
        CommerceCatalogPayloadFields.SIZE,
        optionCodes(values, ProductDraftPayloadFields.SIZE).stream()
            .map(ProductVariantStockCommand::sizeCode)
            .toList());
    catalog.put(
        CommerceCatalogPayloadFields.CERTIFICATES_TO_STRING,
        textList(values, ProductDraftPayloadFields.CERTIFICATE_KEY_LIST));
    catalog.put(
        CommerceCatalogPayloadFields.CERT_VISIBILITY,
        booleanValue(values, ProductDraftPayloadFields.IS_CERTIFICATE_VISIBLE));
    catalog.put(CommerceCatalogPayloadFields.OWNER_SUB, userSub);
    catalog.put(CommerceCatalogPayloadFields.OWNER_NICKNAME, ownerNickname);
    catalog.put(
        CommerceCatalogPayloadFields.THUMBNAIL_IMAGE_KEY,
        text(values, ProductDraftPayloadFields.THUMBNAIL_PRODUCT_IMAGE_KEY));
    catalog.put(
        CommerceCatalogPayloadFields.IMAGE_KEY_LIST,
        textList(values, ProductDraftPayloadFields.IMAGE_KEY_LIST));
    catalog.put(
        CommerceCatalogPayloadFields.TAGS, textList(values, ProductDraftPayloadFields.TAGS));
    catalog.put(CommerceCatalogPayloadFields.STATUS, "REVIEW_PENDING");
    catalog.put(CommerceCatalogPayloadFields.CREATED_AT, Instant.now(clock).toString());
    catalog.put(CommerceCatalogPayloadFields.SALE_START_AT, saleStartAt.toString());
    catalog.put(CommerceCatalogPayloadFields.SALE_END_AT, saleEndAt.toString());
    try {
      return objectMapper.writeValueAsString(catalog);
    } catch (JsonProcessingException exception) {
      throw FileCustomException.invalidArgument(
          "PRODUCT_DRAFT_CREATE catalog payload 변환에 실패했습니다.", exception);
    }
  }

  public RoleProofFilesPayload toRoleProofFilesPayload(Map<String, Object> payload) {
    Object workflowPayload = payload == null ? null : payload.get(WORKFLOW_PAYLOAD);
    if (!(workflowPayload instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument(
          "ROLE_PROOF_FILES_REPLACE workflowPayload is required");
    }
    Map<String, Object> values = new LinkedHashMap<>();
    raw.forEach((key, value) -> values.put(String.valueOf(key), value));
    return new RoleProofFilesPayload(
        requiredText(values, UserWorkflowPayloadFields.ROLE),
        requiredText(values, UserWorkflowPayloadFields.MESSAGE),
        requiredFileMetas(values, UserWorkflowPayloadFields.FILE_METAS));
  }

  public CreateEmojiDraftWorkflow toCreateEmojiDraftWorkflow(Map<String, Object> payload) {
    Map<String, Object> values = workflowValues(payload, "EMOJI_DRAFT_CREATE");
    return new CreateEmojiDraftWorkflow(
        requiredText(values, UserWorkflowPayloadFields.USER_SUB, UserWorkflowPayloadFields.SUB),
        text(values, UserWorkflowPayloadFields.PUB_ID),
        text(values, UserWorkflowPayloadFields.NICKNAME),
        requiredText(values, EmojiDraftPayloadFields.NAME),
        requiredText(values, EmojiDraftPayloadFields.DESCRIPTION),
        requiredBoolean(values, EmojiDraftPayloadFields.IS_DERIVATIVE),
        emojiImages(values),
        textList(values, EmojiDraftPayloadFields.TAGS),
        requiredInstant(values, EmojiDraftPayloadFields.SALE_START_AT),
        requiredInstant(values, EmojiDraftPayloadFields.SALE_END_AT),
        requiredBoolean(values, EmojiDraftPayloadFields.SEARCHABLE),
        requiredDecimal(values, EmojiDraftPayloadFields.PRICE));
  }

  public SubmitMemeEmojiFinalWorkflow toSubmitMemeEmojiFinalWorkflow(Map<String, Object> payload) {
    Map<String, Object> values = workflowValues(payload, "SUBMIT_MEME_EMOJI_PACK");
    return SubmitMemeEmojiFinalWorkflow.of(
        requiredText(values, UserWorkflowPayloadFields.USER_SUB, UserWorkflowPayloadFields.SUB),
        requiredText(values, MemeEmojiFinalPayloadFields.MEME_EMOJI_ID),
        memeEmojiImages(values));
  }

  public SubmitPromotionFinalImageWorkflow toSubmitPromotionFinalImageWorkflow(
      Map<String, Object> payload) {
    Map<String, Object> values = workflowValues(payload, "PROMOTION_SUBMIT_FINAL_IMAGE");
    Map<String, Object> image =
        nestedValues(
            values,
            PromotionFinalImagePayloadFields.PROMOTION_IMAGE,
            "PROMOTION_SUBMIT_FINAL_IMAGE");
    return new SubmitPromotionFinalImageWorkflow(
        requiredText(values, PromotionFinalImagePayloadFields.PROMOTION_ID),
        requiredText(values, UserWorkflowPayloadFields.USER_SUB),
        requiredText(values, UserWorkflowPayloadFields.PUB_ID),
        requiredText(values, UserWorkflowPayloadFields.NICKNAME),
        new SubmitPromotionFinalImageWorkflow.PromotionImage(
            requiredText(image, PromotionFinalImagePayloadFields.KEY),
            requiredText(image, PromotionFinalImagePayloadFields.CONTENT_TYPE),
            requiredLong(image, PromotionFinalImagePayloadFields.SIZE)),
        values.containsKey(PromotionFinalImagePayloadFields.MOBILE_PROMOTION_IMAGE)
            ? promotionImage(values, PromotionFinalImagePayloadFields.MOBILE_PROMOTION_IMAGE) : null);
  }

  private static SubmitPromotionFinalImageWorkflow.PromotionImage promotionImage(
      Map<String, Object> values, String field) {
    var image = nestedValues(values, field, "PROMOTION_SUBMIT_FINAL_IMAGE");
    return new SubmitPromotionFinalImageWorkflow.PromotionImage(
        requiredText(image, PromotionFinalImagePayloadFields.KEY),
        requiredText(image, PromotionFinalImagePayloadFields.CONTENT_TYPE),
        requiredLong(image, PromotionFinalImagePayloadFields.SIZE));
  }

  public record RoleProofFilesPayload(String role, String message, List<S3ObjectMeta> fileMetas) {}

  private static Map<String, Object> workflowValues(Map<String, Object> payload, String eventType) {
    Object workflowPayload = payload == null ? null : payload.get(WORKFLOW_PAYLOAD);
    if (!(workflowPayload instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument(eventType + " workflowPayload is required");
    }
    Map<String, Object> values = new LinkedHashMap<>();
    raw.forEach((key, value) -> values.put(String.valueOf(key), value));
    return values;
  }

  private static Map<String, Object> nestedValues(
      Map<String, Object> values, String fieldName, String eventType) {
    Object value = values.get(fieldName);
    if (!(value instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument(eventType + " " + fieldName + " is required");
    }
    Map<String, Object> nested = new LinkedHashMap<>();
    raw.forEach((key, entryValue) -> nested.put(String.valueOf(key), entryValue));
    return nested;
  }

  private static String requiredText(Map<String, Object> values, String... names) {
    for (String name : names) {
      String value = text(values, name);
      if (value != null && !value.isBlank())
        return validated(() -> ValidationAssert.requireNonBlank(names[0], value));
    }
    return validated(() -> ValidationAssert.requireNonBlank(names[0], null));
  }

  private static String text(Map<String, Object> values, String name) {
    Object value = values.get(name);
    return value == null ? null : String.valueOf(value);
  }

  private static Long requiredLong(Map<String, Object> values, String name) {
    return validated(() -> ValidationAssert.requireNonNull(name, longValue(values, name)));
  }

  private static Long longValue(Map<String, Object> values, String name) {
    Object value = values.get(name);
    if (value == null) return null;
    return validated(
        () -> {
          try {
            return new BigDecimal(String.valueOf(value)).longValueExact();
          } catch (ArithmeticException exception) {
            throw FileCustomException.invalidArgument(name + "은(는) 정수여야 합니다.", exception);
          }
        });
  }

  private static BigDecimal requiredDecimal(Map<String, Object> values, String name) {
    return validated(
        () -> {
          Object value = ValidationAssert.requireNonNull(name, values.get(name));
          return value instanceof BigDecimal decimal
              ? decimal
              : new BigDecimal(String.valueOf(value));
        });
  }

  private static Instant requiredInstant(Map<String, Object> values, String name) {
    return validated(
        () -> {
          Object value = ValidationAssert.requireNonNull(name, values.get(name));
          if (value instanceof Instant instant) return instant;
          if (value instanceof Number number) return Instant.ofEpochMilli(number.longValue());
          return ValidationAssert.requireInstant(name, String.valueOf(value));
        });
  }

  private static boolean booleanValue(Map<String, Object> values, String... names) {
    for (String name : names) {
      Object value = values.get(name);
      if (value instanceof Boolean bool) return bool;
      if (value != null) return Boolean.parseBoolean(String.valueOf(value));
    }
    return false;
  }

  private static Boolean requiredBoolean(Map<String, Object> values, String name) {
    return validated(
        () -> {
          Object value = ValidationAssert.requireNonNull(name, values.get(name));
          ValidationAssert.requireTrue(
              value instanceof Boolean
                  || "true".equalsIgnoreCase(String.valueOf(value))
                  || "false".equalsIgnoreCase(String.valueOf(value)),
              name + "은(는) true 또는 false여야 합니다.");
          return Boolean.valueOf(String.valueOf(value));
        });
  }

  private static <T> T validated(Supplier<T> validation) {
    try {
      return validation.get();
    } catch (IllegalArgumentException exception) {
      throw FileCustomException.invalidArgument(exception.getMessage(), exception);
    }
  }

  private static List<String> textList(Map<String, Object> values, String name) {
    Object value = values.get(name);
    if (!(value instanceof List<?> list)) return List.of();
    return list.stream().filter(Objects::nonNull).map(String::valueOf).toList();
  }

  private static List<S3ObjectMeta> requiredFileMetas(Map<String, Object> values, String name) {
    Object value = values.get(name);
    validated(
        () -> {
          ValidationAssert.requireNonNull(name, value);
          ValidationAssert.requireTrue(
              value instanceof List<?> list && !list.isEmpty(), name + "은(는) 비어 있지 않은 목록이어야 합니다.");
          return value;
        });
    List<?> list = (List<?>) value;

    return list.stream()
        .map(
            item -> {
              if (!(item instanceof Map<?, ?> raw)) {
                throw FileCustomException.invalidArgument(
                    "ROLE_PROOF_FILES_REPLACE fileMetas is invalid");
              }
              Map<String, Object> meta = new LinkedHashMap<>();
              raw.forEach((key, entryValue) -> meta.put(String.valueOf(key), entryValue));
              return S3ObjectMeta.builder()
                  .key(requiredText(meta, "key"))
                  .contentType(requiredText(meta, "contentType"))
                  .size(requiredLong(meta, "size"))
                  .originalFilename(text(meta, "originalFilename"))
                  .build();
            })
        .toList();
  }

  private static List<SubmitMemeEmojiFinalWorkflow.Image> memeEmojiImages(
      Map<String, Object> values) {
    Object value = values.get(MemeEmojiFinalPayloadFields.IMAGES);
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
              Map<String, Object> fields = new LinkedHashMap<>();
              raw.forEach((key, entryValue) -> fields.put(String.valueOf(key), entryValue));
              return new SubmitMemeEmojiFinalWorkflow.Image(
                  requiredLong(fields, MemeEmojiFinalPayloadFields.SIZE),
                  requiredText(fields, MemeEmojiFinalPayloadFields.MIME_TYPE),
                  requiredText(fields, MemeEmojiFinalPayloadFields.FILE_KEY),
                  requiredText(fields, MemeEmojiFinalPayloadFields.ORIGINAL_FILENAME),
                  requiredBoolean(fields, MemeEmojiFinalPayloadFields.IS_PRIMARY));
            })
        .toList();
  }

  private static List<CreateEmojiDraftWorkflow.EmojiImage> emojiImages(Map<String, Object> values) {
    Object value = values.get(EmojiDraftPayloadFields.IMAGES);
    if (!(value instanceof List<?> images) || images.isEmpty())
      throw FileCustomException.invalidArgument("EMOJI_DRAFT_CREATE images is required");

    List<CreateEmojiDraftWorkflow.EmojiImage> result = new java.util.ArrayList<>();
    if (values.containsKey(EmojiDraftPayloadFields.COVER_IMAGE))
      result.add(toEmojiImageRequest(values.get(EmojiDraftPayloadFields.COVER_IMAGE)));

    result.addAll(
        images.stream().map(FileOutboxWorkflowPayloadConverter::toEmojiImageRequest).toList());
    return List.copyOf(result);
  }

  private static CreateEmojiDraftWorkflow.EmojiImage toEmojiImageRequest(Object image) {
    if (!(image instanceof Map<?, ?> raw)) {
      throw FileCustomException.invalidArgument("EMOJI_DRAFT_CREATE images is invalid");
    }
    Map<String, Object> fields = new LinkedHashMap<>();
    raw.forEach((key, entryValue) -> fields.put(String.valueOf(key), entryValue));
    return new CreateEmojiDraftWorkflow.EmojiImage(
        requiredLong(fields, EmojiDraftPayloadFields.SIZE),
        requiredText(fields, EmojiDraftPayloadFields.MIME_TYPE),
        requiredText(fields, EmojiDraftPayloadFields.FILE_KEY),
        requiredText(fields, EmojiDraftPayloadFields.ORIGINAL_FILENAME),
        requiredBoolean(fields, EmojiDraftPayloadFields.IS_PRIMARY));
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }
}
