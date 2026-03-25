package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UpdateProductRequest {
  private final String id;
  private final String userSub;

  private final String name;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;

  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;

  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;

  @Builder
  private UpdateProductRequest(
      String id, String userSub,
      String name, String description,
      Long quantity, BigDecimal price,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images
  ) {
    // 1) 필수값: id, userSub
    this.id = DomainAssert.requireNonBlank("id", id);
    this.userSub = DomainAssert.requireNonBlank("userSub", userSub);

    // 2) 나머지는 null 허용 (PATCH)
    //    - blank 문자열은 "미입력 취급"으로 null로 정규화(선택)
    this.name = normalizeBlankToNull(name);
    this.description = normalizeBlankToNull(description);
    this.coverImageKey = normalizeBlankToNull(coverImageKey);

    // 3) 수량/가격: null 허용. 값이 들어오면 정책 검증만 수행
    if (quantity != null && quantity <= 0)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");
    this.quantity = quantity;

    if (price != null && price.compareTo(BigDecimal.ZERO) <= 0)
      throw new IllegalArgumentException("price는 0보다 커야 합니다.");
    this.price = price;

    // 4) 리스트: null 허용(미입력=유지), empty는 비우기 의미 가능
    //    원소 무결성은 '값이 들어온 경우에만' 검사
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.images = images;
    this.certificates = certificates;

    if (this.imageKeyList != null) assertNoBlankElements("imageKeyList", this.imageKeyList);
    if (this.certificateKeyList != null) assertNoBlankElements("certificateKeyList", this.certificateKeyList);

    // 5) coverImageKey 규칙(선택 적용):
    // - 이미지 관련 필드가 "요청에 포함된 경우"에만 정합성 체크(그 외엔 before 유지가 될 테니까)
    final boolean imageFieldsProvided =
        this.coverImageKey != null || this.imageKeyList != null || this.images != null;

    if (imageFieldsProvided) {
      // 이미지 리스트를 보냈는데 coverImageKey를 안 보냈다? -> 불허
      // PATCH에서 "커버 변경 없음"을 원할 수 있으니, 여기서는 강제하지 않음.
      // 단, coverImageKey를 보낸 경우에는 list 내 포함 여부만 체크(보낸 list가 있을 때만)
      if (this.coverImageKey != null && this.imageKeyList != null && !this.imageKeyList.isEmpty()
          && !this.imageKeyList.contains(this.coverImageKey)) {
        throw new IllegalArgumentException("coverImageKey는 imageKeyList에 포함되어야 합니다.");
      }
    }
  }

  private static String normalizeBlankToNull(String v) {
    return (v == null || v.isBlank()) ? null : v;
  }

  private static void assertNoBlankElements(String fieldName, List<String> list) {
    if (list == null || list.isEmpty()) return;
    for (String s : list) {
      if (s == null || s.isBlank()) {
        throw new IllegalArgumentException(fieldName + "에 공란 값이 포함될 수 없습니다.");
      }
    }
  }
}
