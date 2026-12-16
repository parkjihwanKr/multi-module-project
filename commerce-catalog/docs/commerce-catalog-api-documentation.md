# 카탈로그 상품 카드 응답

## 상세 조회

- 공개: `GET /v1/commerce-catalogs/{id}`
- 인증: `GET /v1/commerce-catalogs/my/{id}`
- 응답: `StandardResponse<GetCommerceCatalogItemResponse>`

`tags`, `color`는 문자열 배열이며 값이 없으면 빈 배열을 반환한다. `categories`는 기존 단일 카테고리 모델의 코드 문자열이며 `category`와 같은 값이다. 기존 `category` 필드도 유지한다.

```json
{
  "price": "12900",
  "category": "FASHION",
  "categories": "FASHION",
  "tags": ["CUTE", "CALM"],
  "color": ["BLACK", "WHITE"]
}
```

## 목록 조회

`GET /v1/commerce-catalogs`와 `GET /v1/commerce-catalogs/my`의 페이지 항목에도 `price`, `tags`, `categories`, `color`를 포함한다. 금액은 기존 상세 응답과 같은 원 단위 숫자 문자열이다. 상품 카드의 가격·첫 번째 태그를 표시하기 위해 상품별 추가 상세 조회를 수행하지 않는다.

ProductsPage 및 MainPage의 추천 상품 카드는 기존 태그 위치에 가격을 표시하고, 이미지 hover 및 카드 링크의 키보드 포커스 시 이미지 오른쪽 하단에 첫 번째 태그만 표시한다. 태그는 링크가 아니다. 태그가 없으면 표시하지 않고 가격이 없으면 `가격 정보 없음`을 표시한다. 준비 중인 빈 상품 카드는 가격을 만들지 않는다.


## 상품명 검색 및 추천 검색

- GET /v1/commerce-catalogs/search?q=고양이키링: 정규화된 이름 정확 조회 + 상품명 코사인 후보 + 문자 2·3-gram 자카드 검증
- GET /v1/commerce-catalogs/search/recommendations?q=친구선물: 설명·카테고리·태그를 포함한 문서의 코사인 기반 의미 검색

두 API는 동일한 필터와 StandardResponse<PageResult<SearchCatalogsResponse>> 계약을 사용하지만 서로의 페이지 토큰을 재사용하지 않는다. 상품명 검색은 q가 필수다. 추천 API는 기존 q 또는 아래 초안 입력을 받는다. 상세 알고리즘·한계·기존 데이터 보정·배포 순서는 [검색 문서](catalog-vector-search-design.md)를 따른다.

추천 상품 초안의 요청 예: `GET /v1/commerce-catalogs/search/recommendations?name=고양이&description=큐트한표정&type=MEME_EMOJI&category=DIGITAL&tags=CUTE,ROMANTIC&limit=5&sort=RELEVANCE`. 실제 요청 값은 URL 인코딩한다.

| 초안 항목 | 파라미터 | 처리 |
|---|---|---|
| 상품명 | name | 선택, 최대 100자. 의미 검색에 반영 |
| 설명 | description | 선택, 최대 700자. 의미 검색에 반영 |
| 상품 타입 | type | PRODUCT / EMOJI / MEME_EMOJI. 메타데이터와 현재 카탈로그 검증 |
| 카테고리 | category | CommerceCatalogCategory 코드. 동일 값 필터 |
| 태그 | tags | CatalogTag 코드, 쉼표 구분, 최대 10개. 모든 태그를 충족해야 함 |

이름·설명을 입력하지 않으면 선택한 타입·카테고리·태그를 검색 문장으로 변환한다. 모든 검색 입력이 비어 있으면 400을 반환한다. 이름·설명은 정확한 문자열 일치 조건이 아니며, 타입·카테고리·태그는 명시적 필터다. 기존 자연어 q의 `큐트한 → 귀여운 → CUTE`, 이모지·밈모지 유형 보완 정책도 유지한다. 다음 페이지 요청에는 같은 다섯 항목과 nextToken을 전달해야 한다.

두 경로는 현재 공개 조건을 충족한 후보를 `searchBoostScore` 내림차순으로 정렬한 뒤 페이지를 나눈다. 상품명 검색의 동점은 이름 일치도·자카드 점수, 추천의 동점은 공급자 의미 관련도 순이다. 응답에 `searchBoostScore`를 포함하며 프론트는 0이 아닌 상품을 `광고 · AD`와 별도 테두리로 구분한다. 화면에는 광고 우선 정렬도 안내한다. 커서 버전 변경으로 이전 검색은 첫 페이지부터 다시 요청해야 한다.

## 관리자 정책 위반 차단

- `PATCH /v1/commerce-catalogs/{id}/policy-violation`
- 기존 세션 인증 필수. 검증된 authorizer 역할이 `ADMIN`일 때만 허용한다. 현재 사용자 도메인의 역할 enum 명칭은 `Role`이며 `ADMIN` 코드로 판정한다.
- 요청 본문은 없다. `id`는 `PRODUCT#원본ID`, `EMOJI#원본ID`, `MEME_EMOJI#원본ID` 형식의 카탈로그 ID다. URL에서는 `#`를 `%23`으로 인코딩한다.
- 원본 Product/Emoji/MemeEmoji를 수정하지 않고 카탈로그의 `status=POLICY_VIOLATION`, `searchable=false`, 상태 인덱스 두 개, 수정 시간·버전·관리자 감사 정보를 원자적으로 갱신한다. 저장된 `catalogType`을 사용하므로 디지털 콘텐츠의 `EMOJI_ITEM` 인덱스도 유지한다.
- 성공: `StandardResponse<{ id, status: "POLICY_VIOLATION", searchable: false }>`.
- 관리자 아님/인증 누락은 403, 카탈로그 없음은 404, 잘못된 ID는 400.
- 원본 생성·수정·승인·재고·판매 스케줄 이벤트는 정책 위반 상태를 해제하지 않는다. 차단 상품은 공개 상세에서 404이며 벡터 후보도 최신 DDB 검증에서 제외된다.

## 검색 필터의 SourceType 규칙

`GET /search`, `GET /search/recommendations`는 `q`, `type`, `category`, `tags`, `minPrice`, `maxPrice`, `colors`, `sizes`를 받는다. `category`는 `CommerceCatalogCategory`, `tags`는 `CatalogTag` 코드다. 여러 태그는 AND, 여러 색상·사이즈는 각 목록 내 OR로 적용한다.

색상·사이즈는 PRODUCT 전용이다. `type` 없이 옵션을 전달하면 PRODUCT로 확정하며, EMOJI/MEME_EMOJI/EMOJI_ITEM에 옵션을 함께 전달하면 400이다. 프론트는 디지털 유형 선택 시 옵션 입력을 숨기고 이전 선택을 비운다. 가격은 최신 카탈로그 가격으로 사후 재검증한다. 조건 변경 시 이전 페이지 커서를 재사용하지 않는다.
