# Cart API Documentation

> 기준 파일: Cart Lambda Handler, CartRequestDto, CartApiConverter, Cart Request/Response classes  
> 문서 파일명: `cart-api-documentation.md`

---

## 1. 공통 사항

### 1.1 Base Path

```http
/v1/carts
```

### 1.2 인증 방식

현재 Cart API는 모두 JWT 기반 인증 정보를 사용한다.

```http
Authorization: Bearer {accessToken}
```

Handler 기준으로 `AuthClaims.extractSub(...)`를 통해 사용자 식별자 `sub`를 추출하며, `sub`가 없거나 blank이면 `403 Forbidden`을 반환한다.

### 1.3 멱등성 키

현재 Cart API 문서 기준으로 멱등성 키를 Header 또는 Body에서 받는 API는 없다.

### 1.4 공통 성공 응답 형식

대부분의 성공 응답은 `StandardResponse.ok(...)` 형태로 감싸서 반환한다.

```json
{
  "ok": true,
  "data": {}
}
```

단, 장바구니 아이템 삭제 API는 현재 Handler 기준으로 문자열 메시지를 성공 응답으로 반환한다.

### 1.5 공통 에러 응답

| 상황 | 응답 |
|---|---|
| 인증 정보 없음 | `403 Forbidden` |
| 요청 Body 없음 | `400 Bad Request` |
| 요청 Body JSON 파싱 실패 | `400 Bad Request` |
| Bean Validation 실패 | `400 Bad Request` / `VALID_ERROR` |
| 요청 값 검증 실패 | `400 Bad Request` |
| 리소스 없음 | `404 Not Found` |
| 도메인 비즈니스 예외 | `DomainErrorHttpMapper` 기준 상태 코드 |
| 조건부 업데이트 충돌 | `409 Conflict` |
| 알 수 없는 서버 오류 | `500 Internal Server Error` |

---

## 2. 장바구니 아이템 생성 API

### 2.1 기본 정보

```http
POST /v1/carts/items
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `create-cart-item-adapters` |
| Handler | `CreateCartItemHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<CreateCartItemResponse>` |

### 2.2 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 2.3 요청 Body

```json
{
  "itemType": "PRODUCT",
  "itemId": "product-001"
}
```

### 2.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `itemType` | String | 필수 | 장바구니 항목 타입 |
| `itemId` | String | 필수 | 장바구니에 담을 대상 ID |

### 2.5 검증 조건

| 필드 | 조건 |
|---|---|
| `itemType` | blank 불가, 50자 이하, `PRODUCT`, `MEME-EMOJI`, `EMOJI` 지원 |
| `itemId` | blank 불가, 100자 이하 |

### 2.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "cart-001",
    "userSub": "user-sub-001",
    "itemType": "PRODUCT",
    "itemId": "product-001",
    "title": "상품명",
    "thumbnailImageKey": "products/cover.png",
    "unitPrice": "12000",
    "selected": true,
    "createdAt": "2026-06-02T00:00:00Z",
    "updatedAt": "2026-06-02T00:00:00Z"
  }
}
```

---

## 3. 장바구니 요약 목록 조회 API

### 3.1 기본 정보

```http
GET /v1/carts/summary
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `get-cart-summary-page-adapters` |
| Handler | `GetCartSummaryPageHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<PageResult<GetCartSummaryPageResponse>>` |

### 3.2 요청 Header

```http
Authorization: Bearer {accessToken}
```

### 3.3 QueryString Parameters

```http
GET /v1/carts/summary?cursor=xxx&size=20&status=ACTIVE
```

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `cursor` | String | 선택 | 커서 기반 페이지 조회용 cursor |
| `size` | String / Number | 선택 | 페이지 크기 |
| `status` | String | 선택 | `ACTIVE` 또는 `PAYMENT_CONFIRMED` 상태로 필터링. 생략하면 전체 조회 |

### 3.4 QueryString 검증 조건

| 필드 | 조건 |
|---|---|
| `cursor` | 값이 있으면 커서 파서가 처리할 수 있는 형식 |
| `size` | 값이 있으면 숫자 형식. `PageRequestDefaults`의 최소/최대 범위로 clamp |
| `status` | 값이 있으면 `CartStatus` 값과 일치해야 함 |

### 3.5 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "cart-001",
        "userSub": "user-sub-001",
        "itemType": "PRODUCT",
        "itemId": "product-001",
        "title": "상품명",
        "thumbnailImageKey": "products/cover.png",
        "unitPrice": "12000",
        "selected": true,
        "createdAt": "2026-06-02T00:00:00Z",
        "updatedAt": "2026-06-02T00:00:00Z"
      }
    ],
    "nextCursor": "next-cursor-value",
    "hasNext": true
  }
}
```

---

## 4. 장바구니 아이템 삭제 API

### 4.1 기본 정보

```http
DELETE /v1/carts/items
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `delete-cart-item-adapters` |
| Handler | `HardDeleteCartHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | String |

### 4.2 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 4.3 요청 Body

```json
{
  "itemIdList": [
    "cart-001",
    "cart-002"
  ]
}
```

### 4.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `itemIdList` | List<String> | 필수 | 삭제할 장바구니 아이템 ID 목록 |

### 4.5 검증 조건

| 필드 | 조건 |
|---|---|
| `itemIdList` | null 불가, 최소 1개 이상, 최대 20개, blank 요소 불가, 중복 불가 |

### 4.6 성공 응답 예시

```json
{
  "ok": true,
  "data": "장바구니 아이템 삭제에 성공했습니다."
}
```

---

## 5. 권한 요약

| API | 인증 | Handler 기준 권한 체크 |
|---|---:|---|
| `POST /v1/carts/items` | 필요 | sub 존재 여부 |
| `GET /v1/carts/summary` | 필요 | sub 존재 여부 |
| `DELETE /v1/carts/items` | 필요 | sub 존재 여부 |

---

## 6. Error Code 요약

`CartExceptionCode` 기준으로 작성한다.

| Code | HTTP Status | Message |
|---|---:|---|
| `CART-001` | 404 | 해당 장바구니를 찾을 수 없습니다. |
| `CART-002` | 500 | 해당 장바구니가 DynamoDb와 연결되지 않았습니다. |
| `CART-003` | 500 | 해당 장바구니 테이블이 구성되지 않았습니다. |
| `CART-004` | 400 | 특정 필드가 누락되었습니다. |
| `CART-005` | 409 | 해당 장바구니 API 요청 도중, 동시 요청 건이 많아 충돌하였습니다. |
| `CART-006` | 404 | 장바구니에 등록할 상품/이모지/밈모지가 존재하지 않습니다. |
| `CART-007` | 400 | 검증을 해야할 파일들 중 하나 이상이 없습니다. |
| `CART-008` | 500 | 장바구니 데이터 처리 중 오류가 발생했습니다. |
| `CART-010` | 403 | 현재 장바구니의 소유자가 아닙니다. |
| `CART-011` | 400 | 삭제할 아이템 아이디를 요청 받지 못했습니다. |
| `CART-012` | 400 | 한 요청에 삭제할 수 있는 장바구니의 갯수는 20개가 최대입니다. |
| `CART-013` | 400 | 장바구니 항목 타입은 필수입니다. |
| `CART-014` | 400 | 지원하지 않는 장바구니 항목 타입입니다. |

---

## 7. 정리 포인트

현재 Cart API는 생성, 조회, 삭제로 나뉜다. 주문 수량은 Checkout에서 결정한다.
Cart의 `unitPrice`는 담을 당시 표시용 가격이며, 주문 금액은 주문 준비 시 현재 상품 가격과 요청 수량으로 계산한다.
기존 DynamoDB 행의 `quantity`와 `totalPrice` 속성은 읽지 않으며 신규 행에는 기록하지 않는다.

### 7.1 장바구니 생성 계열

- `POST /v1/carts/items`

### 7.2 장바구니 조회 계열

- `GET /v1/carts/summary`

### 7.3 장바구니 삭제 계열

- `DELETE /v1/carts/items`

---

## 8. 주의 사항

`DELETE /v1/carts/items`는 현재 Handler 기준으로 `ApiSuccessResponses.ok("장바구니 아이템 삭제에 성공했습니다.", ...)`를 직접 반환한다. 다른 Cart API처럼 명시적 Response DTO가 필요한 경우 별도 응답 객체를 추가할 수 있다.

---
