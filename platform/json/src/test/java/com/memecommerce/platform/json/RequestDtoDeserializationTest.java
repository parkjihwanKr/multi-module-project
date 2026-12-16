package com.memecommerce.platform.json;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class RequestDtoDeserializationTest {
  // Disable reflective final-field writes so a passing test requires creation-time binding.
  private static final ObjectMapper MAPPER = JsonMapper.builder()
      .disable(MapperFeature.ALLOW_FINAL_FIELDS_AS_MUTATORS).build();
  private static final List<String> ROOTS = List.of(
      "com.memecommerce.cart.api.dto.CartRequestDto",
      "com.memecommerce.chatbot.api.ChatbotRequestDto",
      "com.memecommerce.comment.api.dto.CatalogCommentRequestDto",
      "com.memecommerce.comment.api.dto.CommentRequestDto",
      "com.memecommerce.comment.api.dto.ReplyRequestDto",
      "com.memecommerce.emotion.api.dto.EmojiRequestDto",
      "com.memecommerce.file.api.dto.FileRequestDto",
      "com.memecommerce.file.api.dto.RegisterUploadedFilesRequestDto",
      "com.memecommerce.meme.api.dto.MemeRequestDto",
      "com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto",
      "com.memecommerce.notification.api.dto.NotificationRequestDto",
      "com.memecommerce.order.api.dto.OrderRequestDto",
      "com.memecommerce.payment.api.dto.PaymentRequestDto",
      "com.memecommerce.post.api.dto.PostRequestDto",
      "com.memecommerce.product.api.dto.ProductRequestDto",
      "com.memecommerce.promotion.api.dto.PromotionRequestDto",
      "com.memecommerce.reaction.api.dto.ReactionRequestDto",
      "com.memecommerce.user.api.dto.UserEmailRequestDto",
      "com.memecommerce.user.api.dto.UserRequestDto"
  );

  @TestFactory
  Stream<DynamicTest> requestFieldsBindThroughBuilders() {
    return ROOTS.stream().flatMap(name -> dtoTypes(load(name)))
        .filter(type -> fields(type).length > 0)
        .map(type -> DynamicTest.dynamicTest(type.getName(), () -> {
          assertFalse(type.isRecord(), "Request DTOs use classes");
          ObjectNode input = inputFor(type);
          Object first = MAPPER.treeToValue(input, type);
          Object second = MAPPER.treeToValue(input, type);
          assertNotSame(first, second, "Each request must have its own DTO");
          for (Field field : fields(type)) {
            assertTrue(Modifier.isPrivate(field.getModifiers()), field.toString());
            assertTrue(Modifier.isFinal(field.getModifiers()), field.toString());
            field.setAccessible(true);
            if (!ignored(type).contains(field.getName())) {
              assertEquals(input.get(property(field)), fieldValues(field.get(first)), field.toString());
            }
            JsonAlias aliases = field.getAnnotation(JsonAlias.class);
            if (aliases != null && !ignored(type).contains(field.getName())) {
              for (String alias : aliases.value()) {
                ObjectNode aliased = input.deepCopy();
                JsonNode value = aliased.remove(property(field));
                aliased.set(alias, value);
                Object decoded = MAPPER.treeToValue(aliased, type);
                assertEquals(MAPPER.valueToTree(field.get(first)), MAPPER.valueToTree(field.get(decoded)),
                    type.getName() + " alias " + alias);
              }
            }
          }
          JsonIgnoreProperties ignored = type.getAnnotation(JsonIgnoreProperties.class);
          if (ignored != null) {
            ObjectNode extra = input.deepCopy();
            for (String name : ignored.value()) extra.put(name, "ignored-client-value");
            if (ignored.ignoreUnknown()) extra.put("unknownClientField", "ignored");
            assertDoesNotThrow(() -> MAPPER.treeToValue(extra, type));
          }
        }));
  }

  @Test
  void paymentCurrencyDefaultsAndExplicitValuesArePreserved() throws Exception {
    for (String name : List.of("ConfirmDto", "ConfirmOrderDto")) {
      Class<?> type = load("com.memecommerce.payment.api.dto.PaymentRequestDto$" + name);
      assertEquals("KRW", type.getMethod("getCurrency").invoke(MAPPER.readValue("{}", type)));
      assertEquals("USD", type.getMethod("getCurrency").invoke(MAPPER.readValue("{\"currency\":\"USD\"}", type)));
      assertNull(type.getMethod("getCurrency").invoke(MAPPER.readValue("{\"currency\":null}", type)));
    }
  }

  private static Stream<Class<?>> dtoTypes(Class<?> type) {
    return Stream.concat(Stream.of(type), Arrays.stream(type.getDeclaredClasses())
        .filter(nested -> !nested.getSimpleName().endsWith("Builder"))
        .flatMap(RequestDtoDeserializationTest::dtoTypes));
  }

  private static JsonNode fieldValues(Object value) throws IllegalAccessException {
    if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean) {
      return MAPPER.valueToTree(value);
    }
    if (value instanceof List<?> values) {
      var array = MAPPER.createArrayNode();
      for (Object element : values) array.add(fieldValues(element));
      return array;
    }
    var object = MAPPER.createObjectNode();
    for (Field field : fields(value.getClass())) {
      if (!ignored(value.getClass()).contains(field.getName())) {
        field.setAccessible(true);
        object.set(property(field), fieldValues(field.get(value)));
      }
    }
    return object;
  }

  private static Field[] fields(Class<?> type) {
    return Arrays.stream(type.getDeclaredFields()).filter(field -> !Modifier.isStatic(field.getModifiers())
        && !field.isSynthetic()).toArray(Field[]::new);
  }

  private static Set<String> ignored(Class<?> type) {
    JsonIgnoreProperties annotation = type.getAnnotation(JsonIgnoreProperties.class);
    return annotation == null ? Set.of() : Set.of(annotation.value());
  }

  private static String property(Field field) {
    JsonProperty annotation = field.getAnnotation(JsonProperty.class);
    return annotation == null || annotation.value().isEmpty() ? field.getName() : annotation.value();
  }

  private static ObjectNode inputFor(Class<?> type) {
    ObjectNode input = MAPPER.createObjectNode();
    for (Field field : fields(type)) {
      if (!ignored(type).contains(field.getName())) input.set(property(field), valueFor(field.getGenericType()));
    }
    return input;
  }

  private static JsonNode valueFor(Type type) {
    if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == List.class) {
      return MAPPER.createArrayNode().add(valueFor(parameterized.getActualTypeArguments()[0]));
    }
    Class<?> raw = (Class<?>) type;
    if (raw == String.class) return MAPPER.getNodeFactory().textNode("client-value");
    if (raw == Long.class || raw == long.class) return MAPPER.getNodeFactory().numberNode(7L);
    if (raw == Integer.class || raw == int.class) return MAPPER.getNodeFactory().numberNode(7);
    if (raw == Boolean.class || raw == boolean.class) return MAPPER.getNodeFactory().booleanNode(true);
    return inputFor(raw);
  }

  private static Class<?> load(String name) {
    try { return Class.forName(name); }
    catch (ClassNotFoundException failure) { throw new AssertionError(failure); }
  }
}
