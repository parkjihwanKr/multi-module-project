# 세부 상품 분류와 분위기 태그

대분류 계층을 새로 만들지 않고 상품 종류와 분위기 선택 목록부터 구분한다.

- `ProductCategory.detailCategories()`는 새 상품 종류 선택용이다.
  신발(SHOES), 상의(TOP), 하의(BOTTOM), 아우터(OUTER), 후드(HOODIE), 가방(BAG)을 추가했다.
  기존 액세서리, 전자기기, 가구, 문구, 도서, 완구 코드도 목록에 포함한다.
- `CatalogTag.moodTags()`는 분위기/스타일 선택용이며 CUTE, CALM, VINTAGE 등의 태그만 반환한다.
- `CatalogTag.DIGITAL`은 SYSTEM이다. Emoji/MemeEmoji 입력·저장과 카탈로그 DIGITAL 분류를 유지한다.
- 기존 상품 종류, 사용 목적, 판매 정보 태그는 LEGACY 역할로 구분한다.
  기존 enum 상수, code, label과 fromCode/listOf 동작을 유지해 저장 데이터와 기존 API 입력을 읽는다.

기존 `values()`는 호환용 전체 목록이다. 새 선택 목록을 구성하는 호출자는 위의 전용 메서드를 사용한다.
기존 API가 보내는 legacy 태그를 거부하거나 조용히 삭제하지 않는다.
기존 ProductCategory의 GOODS/FASHION/GIFT 등의 코드도 계속 허용하며 자동으로 재분류하지 않는다.
단일 상품 종류를 추측해 바꾸면 기존 검색이나 판매자의 선택을 손상시킬 수 있기 때문이다.

예: 새 분류는 category=SHOES, tags=[MINIMAL, CHIC]로 표현한다.
기존 category=GOODS, tags=[DAILY, GIFT, SHOES]도 동일하게 읽고 저장할 수 있다.
신발 숫자 사이즈 지원은 별도 변경 사항으로, 이번 enum 역할 분리에서 ProductSize 계약은 변경하지 않는다.

이번 변경은 백엔드 enum과 선택 목록 계약에 한정한다. 프런트 등록/검색 선택지 전환과
기존 데이터 이전은 후속 단계에서 진행할 수 있다. JSON 필드명과 카탈로그 이벤트 형식은 유지한다.
