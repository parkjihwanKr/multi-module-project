# Product API Documentation

> 기준 파일: Product Lambda Handler, ProductRequestDto, ProductApiConverter, ProductApiParser, ProductSearchQueryParamParser, SearchProductQueryParams  
> 문서 파일명: `product-api-documentation.md`

---

## 1. 공통 사항

### 1.1 Base Path

```http
/v1/products
```

### 1.2 인증 방식

대부분의 Product API는 JWT 기반 인증 정보를 사용한다.

```http
Authorization: Bearer {accessToken}
```

Handler 기준으로 `AuthClaims.extractSub(...)`를 통해 사용자 식별자 `sub`를 추출한다.

단, 현재 Handler 기준으로 아래 API는 인증 검증이 없다.

| API | 인증 |
|---|---|
| `GET /v1/products/search` | Handler 기준 인증 없음 |
| `GET /v1/products/health` | Handler 기준 인증 없음 |

### 1.3 멱등성 키

현재 Product API 문서 기준으로 멱등성 키를 Header 또는 Body에서 받는 API는 없다.

### 1.4 공통 성공 응답 형식

대부분의 성공 응답은 `StandardResponse.ok(...)` 형태로 감싸서 반환한다.

```json
{
  "ok": true,
  "data": {}
}
```

단, `soft-delete`, `restore` 계열은 `204 No Content` 응답을 반환한다.

### 1.5 공통 에러 응답

| 상황 | 응답 |
|---|---|
| 인증 정보 없음 | `403 Forbidden` |
| 요청 값 검증 실패 | `400 Bad Request` |
| Bean Validation 실패 | `400 Bad Request` / `VALIDATION_ERROR` |
| 리소스 없음 | `404 Not Found` |
| 도메인 비즈니스 예외 | `DomainErrorHttpMapper` 기준 상태 코드 |
| 조건부 업데이트 충돌 | `409 Conflict` |
| 알 수 없는 서버 오류 | `500 Internal Server Error` |

---

## 2. 상품 초안 생성 API

### 2.1 기본 정보

```http
POST /v1/products/drafts
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `create-product-draft-adapters` |
| Handler | `CreateProductDraftHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<CreateProductDraftResponse>` |

### 2.2 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 2.3 요청 Body

```json
{
  "name": "상품명",
  "description": "상품 설명",
  "quantity": 10,
  "price": "12000",
  "categories": "EMOJI",
  "coverImageKey": "products/cover.png",
  "imageKeyList": [
    "products/image-1.png",
    "products/image-2.png"
  ],
  "certificateKeyList": [
    "products/cert-1.png"
  ],
  "images": [
    {
      "key": "products/image-1.png",
      "filename": "image-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "certificates": [
    {
      "key": "products/cert-1.png",
      "filename": "cert-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "isCertificateVisible": true,
  "productTags": [
    "CUTE",
    "FUNNY"
  ],
  "searchable": true,
  "searchBoostScore": 10
}
```

### 2.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `name` | String | 권장 | 상품명 |
| `description` | String | 선택 | 상품 설명 |
| `quantity` | Long | 권장 | 상품 수량 |
| `price` | String | 필수 | 상품 가격. API에서는 String으로 받고 App 계층으로 넘길 때 BigDecimal로 변환 |
| `categories` | String | 선택 | 상품 카테고리 |
| `coverImageKey` | String | 권장 | 대표 이미지 S3 Key |
| `imageKeyList` | List<String> | 선택 | 이미지 S3 Key 목록 |
| `certificateKeyList` | List<String> | 선택 | 인증서 S3 Key 목록 |
| `images` | List<S3ObjectMeta> | 선택 | 이미지 메타데이터 목록 |
| `certificates` | List<S3ObjectMeta> | 선택 | 인증서 메타데이터 목록 |
| `isCertificateVisible` | boolean | 선택 | 인증서 노출 여부 |
| `productTags` | List<String> | 권장 | 상품 태그 목록 |
| `searchable` | boolean | 선택 | 검색 노출 여부 |
| `searchBoostScore` | Long | 선택 | 검색 가중치 점수 |

### 2.5 검증 조건

| 필드 | 조건 |
|---|---|
| `name` | 1자 이상 30자 이하 |
| `description` | 1000자 이하 |
| `quantity` | 0보다 커야 함 |
| `price` | 1자 이상 32자 이하, 숫자 형식, 0보다 커야 함 |
| `categories` | 32자 이하 |
| `coverImageKey` | 1자 이상 512자 이하 |
| `imageKeyList` | 최대 20개, 각 요소 1자 이상 512자 이하 |
| `certificateKeyList` | 최대 20개, 각 요소 1자 이상 512자 이하 |
| `images` | 최대 20개 |
| `certificates` | 최대 20개 |
| `productTags` | 최소 1개, 최대 3개 |

### 2.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "REVIEW_PENDING"
  }
}
```

---

## 3. 상품 상세 조회 API

### 3.1 기본 정보

```http
GET /v1/products/{id}
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `get-product-details-adapters` |
| Handler | `GetProductDetailsHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<GetProductResponse>` |

### 3.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 조회할 상품 ID |

### 3.3 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 3.4 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "name": "상품명",
    "description": "상품 설명",
    "quantity": 10,
    "price": "12000",
    "status": "ON_SALE",
    "categories": "EMOJI",
    "coverImageKey": "products/cover.png",
    "imageKeyList": [
      "products/image-1.png"
    ],
    "productTags": [
      "CUTE",
      "FUNNY"
    ],
    "searchable": true,
    "searchBoostScore": 10
  }
}
```

---

## 4. 상품 요약 목록 조회 API

### 4.1 기본 정보

```http
GET /v1/products/summarized
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `get-product-summary-page-adapters` |
| Handler | `GetProductSummaryPageHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<PageResult<GetSummarizedProductResponse>>` |

### 4.2 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 4.3 QueryString Parameters

```http
GET /v1/products/summarized?cursor=xxx&size=20&status=ON_SALE&mine=true
```

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `cursor` | String | 선택 | 커서 기반 페이지 조회용 cursor |
| `size` | String / Number | 선택 | 페이지 크기 |
| `mine` | String | 선택 | 내 상품만 조회할지 여부 |
| `status` | String | 선택 | 상품 상태 |
| `index` | String | 선택 | 조회 인덱스 |
| `asc` | String | 선택 | 오름차순 여부 |
| `statusPrefix` | String | 선택 | 상태 Prefix 조건 |
| `name` | String | 선택 | 상품명 조건 |
| `namePrefix` | String | 선택 | 상품명 Prefix 조건 |
| `priceFrom` | String | 선택 | 최소 가격 |
| `priceTo` | String | 선택 | 최대 가격 |
| `createdFrom` | String | 선택 | 생성일 시작 조건 |
| `createdTo` | String | 선택 | 생성일 종료 조건 |
| `updatedFrom` | String | 선택 | 수정일 시작 조건 |
| `updatedTo` | String | 선택 | 수정일 종료 조건 |

### 4.4 QueryString 검증 조건

| 필드 | 조건 |
|---|---|
| `cursor` | 값이 있으면 커서 파서가 처리할 수 있는 형식 |
| `size` | 값이 있으면 숫자 형식 |
| `mine` | 값이 있으면 boolean으로 해석 가능한 형식 |
| `asc` | 값이 있으면 boolean으로 해석 가능한 형식 |
| `priceFrom` | 값이 있으면 숫자 형식 |
| `priceTo` | 값이 있으면 숫자 형식 |
| `createdFrom`, `createdTo` | 값이 있으면 날짜/시간 필터로 해석 가능한 형식 |
| `updatedFrom`, `updatedTo` | 값이 있으면 날짜/시간 필터로 해석 가능한 형식 |

### 4.5 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "product-001",
        "name": "상품명",
        "description": "상품 설명",
        "price": "12000",
        "categories": "EMOJI",
        "ownerNickname": "seller",
        "createdAt": "2026-06-02T00:00:00Z",
        "certificateKeyList": [
          "products/cert-1.png"
        ],
        "imageKeyList": [
          "products/image-1.png"
        ],
        "coverImageKey": "products/cover.png",
        "certVisibility": true
      }
    ],
    "nextCursor": "next-cursor-value",
    "hasNext": true
  }
}
```

### 4.6 응답 Item 필드

| 필드 | 타입 | 설명 |
|---|---:|---|
| `id` | String | 상품 ID |
| `name` | String | 상품명 |
| `description` | String | 상품 설명 |
| `price` | BigDecimal | 상품 가격 |
| `categories` | ProductCategory | 상품 카테고리 |
| `ownerNickname` | String | 상품 소유자 닉네임 |
| `createdAt` | String | 상품 생성 시각 |
| `certificateKeyList` | List<String> | 인증서 S3 Key 목록 |
| `imageKeyList` | List<String> | 이미지 S3 Key 목록 |
| `coverImageKey` | String | 대표 이미지 S3 Key |
| `certVisibility` | boolean | 인증서 노출 여부 |

---

## 5. 상품 검색 API

### 5.1 기본 정보

```http
GET /v1/products/search
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `search-products-adapters` |
| Handler | `SearchProductsHandler` |
| 인증 | Handler 기준 인증 없음 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<PageResult<SearchProductsResponse>>` |

### 5.2 QueryString Parameters

```http
GET /v1/products/search?title=dddd&category=EMOJI&tags=CUTE,FUNNY&minPrice=1000&maxPrice=30000&sort=RELEVANCE&limit=20&nextToken=xxx
```

| 이름 | 타입 | 필수 여부 | 기본값 | 설명 |
|---|---:|---:|---:|---|
| `title` | String | 선택 | null | 검색어 |
| `category` | String | 선택 | null | 상품 카테고리 |
| `tags` | String | 선택 | 빈 목록 | 콤마 구분 태그 목록 |
| `minPrice` | String / Number | 선택 | null | 최소 가격 |
| `maxPrice` | String / Number | 선택 | null | 최대 가격 |
| `sort` | String | 선택 | `RELEVANCE` | 정렬 조건 |
| `limit` | String / Number | 선택 | `20` | 조회 개수 |
| `nextToken` | String | 선택 | null | 다음 페이지 토큰 |

### 5.3 QueryString 검증 조건

| 필드 | 조건 |
|---|---|
| `tags` | 콤마(`,`) 기준으로 분리하고 blank 값은 제외 |
| `minPrice` | 숫자 형식, 0 이상 |
| `maxPrice` | 숫자 형식, 0 이상 |
| `minPrice`, `maxPrice` | 둘 다 있으면 `minPrice <= maxPrice` |
| `sort` | `RELEVANCE`, `LATEST`, `PRICE_ASC`, `PRICE_DESC` 중 하나 |
| `limit` | 1 이상 50 이하 |

### 5.4 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "product-001",
        "title": "검색된 상품",
        "description": "상품 설명",
        "category": "EMOJI",
        "tags": [
          "CUTE",
          "FUNNY"
        ],
        "price": "12000",
        "coverImageKey": "products/cover.png",
        "searchBoostScore": 10,
        "createdAt": "2026-06-02T00:00:00Z"
      }
    ],
    "nextToken": "next-token-value"
  }
}
```

### 5.5 응답 Item 필드

| 필드 | 타입 | 설명 |
|---|---:|---|
| `id` | String | 상품 ID |
| `title` | String | 검색 결과 제목 |
| `description` | String | 상품 설명 |
| `category` | String | 상품 카테고리 |
| `tags` | List<String> | 상품 태그 목록 |
| `price` | BigDecimal | 상품 가격 |
| `coverImageKey` | String | 대표 이미지 S3 Key |
| `searchBoostScore` | Long | 검색 가중치 점수 |
| `createdAt` | Instant | 상품 생성 시각 |

---

## 6. 상품명 중복 확인 API

### 6.1 기본 정보

```http
GET /v1/products/name/duplicate
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `check-product-name-availability-adapters` |
| Handler | `CheckProductNameAvailabilityHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<String>` |

### 6.2 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 6.3 QueryString Parameters

```http
GET /v1/products/name/duplicate?productName=상품명
```

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productName` | String | 필수 | 중복 확인할 상품명 |

### 6.4 QueryString 검증 조건

| 필드 | 조건 |
|---|---|
| `productName` | blank 불가 |

### 6.5 성공 응답 예시

```json
{
  "ok": true,
  "data": "해당 상품명을 사용할 수 있습니다."
}
```

---

## 7. 상품 수정 API

### 7.1 기본 정보

```http
PATCH /v1/products/{id}
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `patch-product-adapters` |
| Handler | `PatchProductHandler` |
| 인증 | 필요 |
| 권한 | `SELLER` 또는 `ADMIN` |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<PatchProductResponse>` |

### 7.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 수정할 상품 ID |

### 7.3 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 7.4 요청 Body

```json
{
  "name": "수정 상품명",
  "description": "수정 상품 설명",
  "quantity": 20,
  "price": "15000",
  "categories": "EMOJI",
  "coverImageKey": "products/cover-new.png",
  "imageKeyList": [
    "products/cover-new.png",
    "products/image-2.png"
  ],
  "certificateKeyList": [
    "products/cert-1.png"
  ],
  "images": [
    {
      "key": "products/cover-new.png",
      "filename": "cover-new.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "certificates": [
    {
      "key": "products/cert-1.png",
      "filename": "cert-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "isCertVisibility": true,
  "productTags": [
    "CUTE",
    "FUNNY"
  ],
  "searchable": true,
  "searchBoostScore": 20
}
```

### 7.5 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `name` | String | 선택 | 상품명 |
| `description` | String | 선택 | 상품 설명 |
| `quantity` | Long | 선택 | 상품 수량 |
| `price` | String | 선택 | 상품 가격. 존재하면 BigDecimal로 변환 |
| `categories` | String | 선택 | 상품 카테고리 |
| `coverImageKey` | String | 선택 | 대표 이미지 S3 Key |
| `imageKeyList` | List<String> | 선택 | 이미지 S3 Key 목록 |
| `certificateKeyList` | List<String> | 선택 | 인증서 S3 Key 목록 |
| `images` | List<S3ObjectMeta> | 선택 | 이미지 메타데이터 목록 |
| `certificates` | List<S3ObjectMeta> | 선택 | 인증서 메타데이터 목록 |
| `isCertVisibility` | Boolean | 선택 | 인증서 노출 여부 |
| `productTags` | List<String> | 선택 | 상품 태그 목록 |
| `searchable` | Boolean | 선택 | 검색 노출 여부 |
| `searchBoostScore` | Long | 선택 | 검색 가중치 점수 |

### 7.6 검증 조건

| 필드 | 조건 |
|---|---|
| `name` | 1자 이상 80자 이하 |
| `description` | 1000자 이하 |
| `quantity` | 0보다 커야 함 |
| `price` | 1자 이상 32자 이하, 존재하면 숫자 형식, 0보다 커야 함 |
| `categories` | 32자 이하 |
| `coverImageKey` | 1자 이상 512자 이하 |
| `imageKeyList` | 최대 20개, 각 요소 1자 이상 512자 이하 |
| `certificateKeyList` | 최대 20개, 각 요소 1자 이상 512자 이하 |
| `images` | 최대 20개 |
| `certificates` | 최대 20개 |
| `coverImageKey` | 값이 있으면 `imageKeyList` 안에 포함되어야 함 |
| `productTags` | 값이 있으면 최소 1개, 최대 3개 |

### 7.7 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "name": "수정 상품명",
    "status": "ON_SALE"
  }
}
```

---

## 8. 상품 태그 수정 API

### 8.1 기본 정보

```http
PATCH /v1/products/{id}/tags
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `patch-product-tags-adapters` |
| Handler | `PatchProductTagsHandler` |
| 인증 | 필요 |
| 권한 | `SELLER` |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<PatchProductTagsResponse>` |

### 8.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 태그를 수정할 상품 ID |

### 8.3 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 8.4 요청 Body

```json
{
  "productTags": [
    "CUTE",
    "FUNNY",
    "TRENDING"
  ]
}
```

### 8.5 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productTags` | List<String> | 필수 | 변경할 상품 태그 목록 |

### 8.6 검증 조건

| 필드 | 조건 |
|---|---|
| `productTags` | 최소 1개, 최대 3개 |

### 8.7 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "productTags": [
      "CUTE",
      "FUNNY",
      "TRENDING"
    ]
  }
}
```

---

## 9. 상품 승인 API

### 9.1 기본 정보

```http
PATCH /v1/products/{id}/approve
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `approve-product-adapters` |
| Handler | `ApproveProductHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<ApproveRejectProductResponse>` |

### 9.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 승인할 상품 ID |

### 9.3 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 9.4 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "ON_SALE",
    "updatedAt": "2026-06-02T00:00:00Z",
    "message": "해당 상품 판매를 승인하였습니다. "
  }
}
```

---

## 10. 상품 반려 API

### 10.1 기본 정보

```http
PATCH /v1/products/{id}/reject
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `reject-product-adapters` |
| Handler | `RejectProductHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<ApproveRejectProductResponse>` |

### 10.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 반려할 상품 ID |

### 10.3 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 10.4 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "REJECTED",
    "updatedAt": "2026-06-02T00:00:00Z",
    "message": "해당 상품 판매를 거절하였습니다."
  }
}
```

---

## 11. 상품 소프트 삭제 API

### 11.1 기본 정보

```http
PATCH /v1/products/{id}/soft-delete
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `soft-delete-product-adapters` |
| Handler | `SoftDeleteProductHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | 없음 |

### 11.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 소프트 삭제할 상품 ID |

### 11.3 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 11.4 성공 응답

```http
204 No Content
```

---

## 12. 상품 복구 API

### 12.1 기본 정보

```http
PATCH /v1/products/{id}/restore
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `restore-product-adapters` |
| Handler | `RestoreProductHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | 없음 |

### 12.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 복구할 상품 ID |

### 12.3 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 12.4 성공 응답

```http
204 No Content
```

---

## 13. 상품 헬스 체크 API

### 13.1 기본 정보

```http
GET /v1/products/health
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `health-check-product-adapters` |
| Handler | `HealthCheckProductHandler` |
| 인증 | Handler 기준 인증 없음 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<Map<String, Object>>` |

### 13.2 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "status": "ok",
    "service": "product",
    "env": "dev",
    "ts": "2026-06-02T00:00:00Z"
  }
}
```

---

## 14. 내부 이벤트 Handler

아래 Handler는 HTTP API가 아니라 내부 이벤트 처리용이다.

### 14.1 ProductDraftCreatedStreamHandler

| 항목 | 값 |
|---|---|
| Trigger | DynamoDB Stream |
| Handler | `ProductDraftCreatedStreamHandler` |
| Converter | `ProductDraftCreatedStreamCommandConverter` |
| Service | `ProductEventApplicationServiceV1.publishDraftCreated(...)` |
| 역할 | Product Draft 생성 이벤트 중 `REVIEW_PENDING` 상태의 Insert 이벤트를 추출하여 Queue 발행 Command로 변환 |

### 14.2 ProductDraftCreatedConsumeHandler

| 항목 | 값 |
|---|---|
| Trigger | SQS |
| Handler | `ProductDraftCreatedConsumeHandler` |
| Converter | `ProductDraftCreatedConsumeConverter` |
| Service | `ProductEventApplicationServiceV1.consumeDraftCreated(...)` |
| 역할 | Queue 메시지를 `ProductDraftCreatedQueueMessage`로 역직렬화 후 상품 초안 생성 이벤트 소비 |
| 실패 처리 | 실패한 SQS Message ID를 `SQSBatchResponse.BatchItemFailure`로 반환 |

---

## 15. 권한 요약

| API | 인증 | Handler 기준 권한 체크 |
|---|---:|---|
| `POST /v1/products/drafts` | 필요 | sub 존재 여부 |
| `GET /v1/products/{id}` | 필요 | sub 존재 여부 |
| `GET /v1/products/summarized` | 필요 | sub 존재 여부 |
| `GET /v1/products/search` | 없음 | 없음 |
| `GET /v1/products/name/duplicate` | 필요 | sub 존재 여부 |
| `PATCH /v1/products/{id}` | 필요 | `SELLER` 또는 `ADMIN` |
| `PATCH /v1/products/{id}/tags` | 필요 | `SELLER` |
| `PATCH /v1/products/{id}/approve` | 필요 | sub 존재 여부 |
| `PATCH /v1/products/{id}/reject` | 필요 | sub 존재 여부 |
| `PATCH /v1/products/{id}/soft-delete` | 필요 | sub 존재 여부 |
| `PATCH /v1/products/{id}/restore` | 필요 | sub 존재 여부 |
| `GET /v1/products/health` | 없음 | 없음 |

---

## 16. 정리 포인트

현재 Product API는 크게 네 그룹으로 나뉜다.

### 16.1 상품 생성/수정 계열

- `POST /v1/products/drafts`
- `PATCH /v1/products/{id}`
- `PATCH /v1/products/{id}/tags`

### 16.2 상품 조회/검색 계열

- `GET /v1/products/{id}`
- `GET /v1/products/summarized`
- `GET /v1/products/search`
- `GET /v1/products/name/duplicate`

### 16.3 상품 상태 전이 계열

- `PATCH /v1/products/{id}/approve`
- `PATCH /v1/products/{id}/reject`
- `PATCH /v1/products/{id}/soft-delete`
- `PATCH /v1/products/{id}/restore`

### 16.4 운영/이벤트 계열

- `GET /v1/products/health`
- `ProductDraftCreatedStreamHandler`
- `ProductDraftCreatedConsumeHandler`

---

## 17. 주의 사항

`approve`, `reject`, `soft-delete`, `restore` Handler는 현재 Handler 코드 기준으로는 `sub` 존재 여부를 직접 확인하거나 App 계층으로 전달하는 형태다.

`approve`, `reject` API의 관리자 권한 검증은 `ApproveRejectProductApplicationServiceImplV1`에서 `userQueryOutboundPort.validAdminRole(sub)` 호출로 수행한다. Handler는 role 값을 직접 확인하지 않고 `sub`와 상품 ID, 승인 여부만 `ApproveRejectProductRequest`로 전달한다.

`PATCH /v1/products/{id}`는 Handler에서 `AuthClaims.extractRole(...)`로 role을 추출하고 `SELLER` 또는 `ADMIN`인지 검증한다.

또한 `GET /v1/products/search`와 `GET /v1/products/health`는 Handler 기준 인증 검증이 없다. 공개 API로 둘 의도가 아니라면 JWT Authorizer 또는 Handler 내부 인증 검증 추가가 필요하다.

---

## 18. Error Code 요약

`ProductExceptionCode` 기준으로 작성한다.

| Code | HTTP Status | Message |
|---|---:|---|
| `PRODUCT-001` | 404 | 해당 상품을 찾을 수 없습니다. |
| `PRODUCT-002` | 400 | custom message |
| `PRODUCT-003` | 400 | custom message |
| `PRODUCT-004` | 400 | 현재 상품은 판매 중이지 않습니다. |
| `PRODUCT-005` | 400 | 현재 상품의 재고량보다 더 많이 요청하였습니다. |
| `PRODUCT-006` | 400 | 중복되는 상품명이 존재합니다. |
| `PRODUCT-007` | 403 | 해당 상품의 주인과 로그인한 사람은 일치하지 않습니다. |
| `PRODUCT-008` | 500 | 해당 상품의 테이블 이름이 등록되지 않았습니다. |
| `PRODUCT-009` | 500 | 해당 상품의 DDB 클라이언트와 연결되지 않았습니다. |
| `PRODUCT-010` | 400 | 해당 상품은 수정할 수 없는 상태입니다. |
| `PRODUCT-011` | 400 | 지원하지 않는 상품 태그입니다. |
| `PRODUCT-012` | 400 | 상품이 삭제된 상태가 아닙니다. |
| `PRODUCT-013` | 400 | 이미 삭제된 상품입니다. |
| `PRODUCT-014` | 400 | 상품 삭제/복원 요청 정보가 필요합니다. |
| `PRODUCT-015` | 400 | 상품 삭제/복원 요청자 정보가 필요합니다. |
| `PRODUCT-016` | 404 | 삭제/복원할 상품 정보를 찾을 수 없습니다. |
| `PRODUCT-017` | 400 | 상품 삭제/복원 요청 시간이 필요합니다. |
| `PRODUCT-018` | 400 | 상품 소유자 정보가 필요합니다. |
| `PRODUCT-019` | 400 | 요청자 식별 정보가 필요합니다. |
| `PRODUCT-020` | 403 | 현재 역할로는 상품 삭제/복원을 요청할 수 없습니다. |
| `PRODUCT-021` | 400 | 상품 상태 변경 직후에는 삭제/복원을 다시 요청할 수 없습니다. |
| `PRODUCT-022` | 400 | 현재 상품 상태에서는 삭제할 수 없습니다. |
| `PRODUCT-023` | 400 | 현재 상품 상태에서는 복원할 수 없습니다. |
| `PRODUCT-024` | 400 | 상품을 복원하기 위한 이전 상태 정보가 필요합니다. |
| `PRODUCT-025` | 400 | 상품을 복원할 수 없는 이전 상태입니다. |
| `PRODUCT-026` | 409 | 상품 정보가 이미 변경되었습니다. 다시 조회 후 요청해주세요. |
| `PRODUCT-027` | 409 | 상품 상태 변경 조건을 만족하지 않습니다. |
| `PRODUCT-028` | 400 | 상품 상태 정렬키 정보가 필요합니다. |
| `PRODUCT-029` | 400 | 지원하지 않는 상품 검색 Provider입니다. |
| `PRODUCT-030` | 400 | custom message |
| `PRODUCT-031` | 400 | custom message |
| `PRODUCT-032` | 403 | 상품을 생성할 권한이 없습니다. |
| `PRODUCT-033` | 403 | 상품을 수정할 권한이 없습니다. |
