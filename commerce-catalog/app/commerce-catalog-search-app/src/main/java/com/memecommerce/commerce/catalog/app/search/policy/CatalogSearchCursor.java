package com.memecommerce.commerce.catalog.app.search.policy;

import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogSearchText;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import lombok.Getter;

@Getter
public final class CatalogSearchCursor {

  public enum Phase {
    RANKED
  }

  private final Phase phase;
  private final String token;
  private final List<String> promotedIds;

  private CatalogSearchCursor(Phase phase, String token, List<String> promotedIds) {
    this.phase = phase;
    this.token = token;
    this.promotedIds = List.copyOf(promotedIds);
  }

  public static CatalogSearchCursor decode(
      SearchCatalogsRequest request, CatalogSearchDocumentType type) {
    // 첫 요청에는 클라이언트 커서가 없으므로 최종 정렬 결과의 0번부터 읽는다.
    if (request.getNextToken().isEmpty()) {
      return new CatalogSearchCursor(Phase.RANKED, "0", List.of());
    }

    try (var input =
        new DataInputStream(
            new ByteArrayInputStream(Base64.getUrlDecoder().decode(request.getNextToken())))) {
      // 형식 버전·문서 유형·요청 조건 해시를 확인한다. 제목 검색과 추천의 커서를 분리한다.
      int version = input.readInt();
      if ((version != 2 && version != 3)
          || !input.readUTF().equals(type.name())
          || !input.readUTF().equals(fingerprint(request))) {
        throw new IllegalArgumentException("검색 조건과 페이지 토큰이 일치하지 않습니다.");
      }
      Phase phase = Phase.valueOf(input.readUTF());
      String token = input.readUTF();
      var promotedIds = new ArrayList<String>();
      if (version == 3) {
        int count = input.readUnsignedByte();
        if (count > 5 || type != CatalogSearchDocumentType.TITLE)
          throw new IllegalArgumentException("검색 프로모션 토큰이 유효하지 않습니다.");
        for (int index = 0; index < count; index++) promotedIds.add(input.readUTF());
        if (promotedIds.stream().distinct().count() != count)
          throw new IllegalArgumentException("검색 프로모션 토큰이 유효하지 않습니다.");
      }
      // 클라이언트 커서에는 최종 목록의 숫자 오프셋만 허용한다.
      if (input.available() != 0 || !token.matches("[0-9]{1,9}")) {
        throw new IllegalArgumentException("검색 페이지 토큰이 유효하지 않습니다.");
      }
      return new CatalogSearchCursor(phase, token, promotedIds);
    } catch (IOException | IllegalArgumentException exception) {
      throw new IllegalArgumentException("검색 페이지 토큰이 유효하지 않습니다.", exception);
    }
  }

  public static String encode(
      SearchCatalogsRequest request, CatalogSearchDocumentType type, Phase phase, String token) {
    return encode(request, type, phase, token, List.of());
  }

  public static String encode(
      SearchCatalogsRequest request, CatalogSearchDocumentType type, Phase phase, String token,
      List<String> promotedIds) {
    try {
      // 다음 요청에서 같은 검색 조건을 확인할 수 있도록 오프셋과 조건 해시를 함께 저장한다.
      var bytes = new ByteArrayOutputStream();
      try (var output = new DataOutputStream(bytes)) {
        output.writeInt(promotedIds.isEmpty() ? 2 : 3);
        output.writeUTF(type.name());
        output.writeUTF(fingerprint(request));
        output.writeUTF(phase.name());
        output.writeUTF(token);
        if (!promotedIds.isEmpty()) {
          output.writeByte(promotedIds.size());
          for (String id : promotedIds) output.writeUTF(id);
        }
      }
      // 쿼리 파라미터로 전달할 수 있도록 URL-safe Base64로 인코딩한다.
      String cursor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
      if (cursor.length() > 8192) {
        throw new IllegalStateException("검색 페이지 토큰 크기를 초과했습니다.");
      }
      return cursor;
    } catch (IOException exception) {
      throw new IllegalStateException("검색 페이지 토큰을 생성하지 못했습니다.", exception);
    }
  }

  private static String fingerprint(SearchCatalogsRequest request) {
    try {
      var bytes = new ByteArrayOutputStream();
      try (var output = new DataOutputStream(bytes)) {
        // 결과 집합과 페이지 크기를 결정하는 조건을 일정한 순서로 직렬화한다.
        for (String value :
            List.of(
                request.getTitle(),
                request.getSourceType(),
                request.getCategory(),
                request.getStatus(),
                request.getSort(),
                String.valueOf(request.getLimit()),
                request.getMinPrice() == null ? "" : request.getMinPrice().toPlainString(),
                request.getMaxPrice() == null ? "" : request.getMaxPrice().toPlainString())) {
          output.writeUTF(value);
        }
        writeList(output, request.getTags().stream().map(tag -> tag.getCode()).toList());
        writeList(output, request.getColors());
        writeList(output, request.getSizes());
      }
      return CatalogSearchText.sha256(Base64.getEncoder().encodeToString(bytes.toByteArray()));
    } catch (IOException exception) {
      throw new IllegalStateException("검색 조건을 확인하지 못했습니다.", exception);
    }
  }

  private static void writeList(DataOutputStream output, List<String> values) throws IOException {
    output.writeInt(values.size());
    // 태그·색상·사이즈 목록은 값의 순서만 바뀌어도 동일한 조건으로 처리한다.
    for (String value : values.stream().sorted().toList()) {
      output.writeUTF(value);
    }
  }
}
