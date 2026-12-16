package com.memecommerce.commerce.catalog.app.search.policy;

import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import java.util.regex.Pattern;

/** 추천 문장에 명시된 분위기와 상품 유형만 보완한다. 나머지 문맥은 의미 검색에 유지한다. */
public final class CatalogRecommendationQueryPolicy {
  private static final Pattern CUTE_ALIAS = word("큐트한|큐트|cute");
  private static final Pattern EMOJI = word("이모지|emoji");
  private static final Pattern MEME_EMOJI = word("밈모지|밈\\s*이모지|meme\\s*emoji");
  private static final Pattern NEGATION = Pattern.compile("말고|제외|아닌|않|싫|빼고|없이|말아|말았|아니|안\\s|not\\b|without\\b", Pattern.CASE_INSENSITIVE);

  private CatalogRecommendationQueryPolicy() {}

  public static SearchCatalogsRequest resolve(SearchCatalogsRequest command) {
    String query = CUTE_ALIAS.matcher(command.getTitle()).replaceAll(CatalogTag.CUTE.getLabel());
    // 부정 문맥은 단순 키워드만으로 반대 의미의 필터를 만들지 않는다.
    if (NEGATION.matcher(query).find()) return command.toBuilder().title(query).build();

    List<CatalogTag> tags = command.getTags().isEmpty()
        ? CatalogTag.moodTags().stream()
            .filter(tag -> word(Pattern.quote(tag.getLabel())).matcher(query).find())
            .toList()
        : command.getTags();
    String sourceType = command.getSourceType();
    if (sourceType.isEmpty()) {
      if (MEME_EMOJI.matcher(query).find()) sourceType = "MEME_EMOJI";
      else if (EMOJI.matcher(query).find()) sourceType = "EMOJI";
    }
    return command.toBuilder().title(query).tags(tags).sourceType(sourceType).build();
  }

  private static Pattern word(String alternatives) {
    return Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + alternatives + ")(?![\\p{L}\\p{N}])",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  }
}
