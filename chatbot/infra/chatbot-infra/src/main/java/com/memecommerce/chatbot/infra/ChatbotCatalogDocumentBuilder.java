package com.memecommerce.chatbot.infra;

import com.memecommerce.chatbot.contract.ChatbotCatalogCandidate;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.stream.Collectors;

/** 상품명 검색은 제목만, 추천 검색은 공개 설명·카테고리·등록 태그까지 임베딩한다. */
final class ChatbotCatalogDocumentBuilder {

  private ChatbotCatalogDocumentBuilder() {}

  static String title(ChatbotCatalogCandidate item) {
    return "상품명: " + plainText(item.getTitle(), 1000);
  }

  static String recommendation(ChatbotCatalogCandidate item) {
    // 등록된 값만 문서에 넣으며 용도·소재·계절 등의 정보를 추측해서 생성하지 않는다.
    String tags =
        item.getTags().stream()
            .map(ChatbotCatalogDocumentBuilder::tagLabel)
            .collect(Collectors.joining(", "));
    return String.join(
        "\n",
        title(item),
        "설명: " + plainText(item.getDescription(), 4000),
        "카테고리: " + plainText(item.getCategory(), 100),
        "태그: " + plainText(tags, 500));
  }

  private static String tagLabel(String code) {
    return Arrays.stream(CatalogTag.values())
        .filter(tag -> tag.getCode().equals(code))
        .map(CatalogTag::getLabel)
        .findFirst()
        .orElse(code);
  }

  private static String plainText(String value, int maximumLength) {
    String plain =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replaceAll("(?is)<(script|style)\\b[^>]*>.*?</\\1\\s*>", " ")
            .replaceAll("<[^>]+>", " ")
            .replaceAll("[\\p{Z}\\s\\p{Cc}]+", " ")
            .strip();
    int length = plain.codePointCount(0, plain.length());
    return length <= maximumLength
        ? plain
        : plain.substring(0, plain.offsetByCodePoints(0, maximumLength));
  }
}
