# Order API Documentation

> 기준 파일: Order Lambda Handler, OrderRequestDto, OrderApiConverter, OrderApiParser, Order Response classes  
> 문서 파일명: `order-api-documentation.md`

---

## 1. 공통 사항

### 1.1 Base Path

```http
/v1/orders
```

### 1.2 인증 방식

대부분의 Order API는 JWT 기반 인증 정보를 사용한다.

```http
Authorization: Bearer {accessToken}
```

Handler 기준으로 `AuthClaims.extractSub(...)`를 통해 사용자 식별자 `sub`를 추출한다.

### 1.3 멱등성 키

일부 주문 생성/준비 API는 Header 기반 멱등성 키를 사용한다.

```http
Idempotency-Key: {idempotencyKey}
```

현재 Handler 기준으로 아래 API는 Header에서 멱등성 키를 읽는다.

| API | 멱등성 키 위치 |
|---|---|
| `POST /v1/orders/prepare` | Header |
| `POST /v1/orders/from-cart` | Header |

아래 API는 요청 Body에서 멱등성 키를 받는다.

| API | 멱등성 키 위치 |
|---|---|
| `PATCH /v1/orders/{id}` | Body |
| `PATCH /v1/orders/{orderId}/cancel` | Body |
| `PATCH /v1/orders/{orderId}/refund` | Body |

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

## 2. 주문 준비 API

### 2.1 기본 정보

```http
POST /v1/orders/prepare
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `prepare-order-handler` |
| Handler | `PrepareOrderHandler` |
| 인증 | 필요 |
| 멱등성 키 | Header |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<PrepareOrderResponse>` |

### 2.2 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
Idempotency-Key: {idempotencyKey}
```

### 2.3 요청 Body

```json
{
  "productId": "product-001",
  "price": "12000",
  "quantity": 2,
  "overwriteExisting": false,
  "useProfileShippingInfo": false,
  "recipientName": "홍길동",
  "recipientPhoneNumber": "010-1234-5678",
  "recipientAddress": "서울특별시 ...",
  "shippingMemo": "문 앞에 놓아주세요."
}
```

### 2.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productId` | String | 필수 | 주문 준비 대상 상품 ID |
| `price` | String | 필수 | 상품 단가. API에서는 String으로 받고 App 계층으로 넘길 때 BigDecimal로 변환 |
| `quantity` | Long | 필수 | 주문 수량 |
| `overwriteExisting` | Boolean | 필수 | 기존 준비 주문 덮어쓰기 여부 |
| `useProfileShippingInfo` | Boolean | 필수 | 프로필 배송지 정보 사용 여부 |
| `recipientName` | String | 선택 | 수령인 이름 |
| `recipientPhoneNumber` | String | 선택 | 수령인 전화번호 |
| `recipientAddress` | String | 선택 | 수령인 주소 |
| `shippingMemo` | String | 선택 | 배송 메모 |

### 2.5 검증 조건

| 필드 | 조건 |
|---|---|
| `productId` | null 불가 |
| `price` | null 불가, 숫자 형식, 0보다 커야 함 |
| `quantity` | null 불가, 0보다 커야 함 |
| `overwriteExisting` | null 불가 |
| `useProfileShippingInfo` | null 불가 |
| `recipientName` | 64자 이하 |
| `recipientPhoneNumber` | 32자 이하 |
| `recipientAddress` | 255자 이하 |
| `shippingMemo` | 255자 이하 |

### 2.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "orderId": "order-001",
    "idempotencyKey": "idem-001",
    "productId": "product-001",
    "quantity": 2,
    "totalPrice": 24000,
    "status": "PREPARE",
    "prepareMode": "CREATE",
    "duplicated": false,
    "reservationExpiresAtEpochMillis": 1760000000000
  }
}
```

---

## 3. 장바구니 기반 주문 생성 API

### 3.1 기본 정보

```http
POST /v1/orders/from-cart
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `create-order-from-cart-adapters` |
| Handler | `CreateOrderFromCartHandler` |
| 인증 | 필요 |
| 멱등성 키 | Header |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<CreateOrderFromCartResponse>` |

### 3.2 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
Idempotency-Key: {idempotencyKey}
```

### 3.3 요청 Body

```json
{
  "cartItemIds": [
    "cart-item-001",
    "cart-item-002"
  ],
  "useProfileShippingInfo": false,
  "recipientName": "홍길동",
  "recipientPhoneNumber": "010-1234-5678",
  "recipientAddress": "서울특별시 ...",
  "shippingMemo": "문 앞에 놓아주세요."
}
```

### 3.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `cartItemIds` | List<String> | 필수 | 주문 생성 대상 장바구니 항목 ID 목록 |
| `useProfileShippingInfo` | Boolean | 필수 | 프로필 배송지 정보 사용 여부 |
| `recipientName` | String | 선택 | 수령자 이름 |
| `recipientPhoneNumber` | String | 선택 | 수령자 전화번호 |
| `recipientAddress` | String | 선택 | 수령자 주소 |
| `shippingMemo` | String | 선택 | 배송 메모 |

### 3.5 검증 조건

| 필드 | 조건 |
|---|---|
| `cartItemIds` | null 불가, 최소 1개 이상, blank 요소 불가 |
| `useProfileShippingInfo` | null 불가 |
| `recipientName` | 64자 이하 |
| `recipientPhoneNumber` | 32자 이하 |
| `recipientAddress` | 255자 이하 |
| `shippingMemo` | 255자 이하 |

### 3.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "orderId": "order-001",
    "idempotencyKey": "idem-001",
    "amount": 24000,
    "orderName": "상품명 외 1건",
    "status": "PREPARE",
    "reservationExpiresAtEpochMillis": 1760000000000,
    "items": [
      {
        "cartItemId": "cart-item-001",
        "productId": "product-001",
        "productName": "상품명",
        "quantity": 1,
        "unitPrice": 12000,
        "totalPrice": 12000
      }
    ]
  }
}
```

---

## 4. 주문 수정 / 결제 요청 정보 반영 API

### 4.1 기본 정보

```http
PATCH /v1/orders/{id}
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `patch-order-adapters` |
| Handler | `PatchMyOrderHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<PatchOrderResponse>` |

### 4.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 주문 ID |

### 4.3 요청 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 4.4 요청 Body

```json
{
  "productId": "product-001",
  "paymentKey": "payment-key-001",
  "amount": 24000,
  "quantity": 2,
  "paymentMethod": "CARD",
  "paymentProvider": "TOSS",
  "memo": "결제 요청 메모",
  "idempotencyKey": "idem-001",
  "currency": "KRW"
}
```

### 4.5 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productId` | String | 필수 | 상품 ID |
| `paymentKey` | String | 필수 | 결제 키 |
| `amount` | Long | 필수 | 결제 금액 |
| `quantity` | Long | 필수 | 주문 수량 |
| `paymentMethod` | String | 선택 | 결제 수단 |
| `paymentProvider` | String | 선택 | 결제 제공자 |
| `memo` | String | 선택 | 메모 |
| `idempotencyKey` | String | 필수 | 멱등 키 |
| `currency` | String | 선택 | 통화 코드 |

### 4.6 검증 조건

| 필드 | 조건 |
|---|---|
| `productId` | blank 불가 |
| `paymentKey` | blank 불가 |
| `amount` | null 불가, 0보다 커야 함 |
| `quantity` | null 불가, 0보다 커야 함 |
| `paymentMethod` | 32자 이하 |
| `paymentProvider` | 32자 이하 |
| `memo` | 255자 이하 |
| `idempotencyKey` | blank 불가, 8자 이상 128자 이하, 정규식 `^[A-Za-z0-9._:-]+$` |
| `currency` | 선택 |

### 4.7 정책 검증 요약

정책 계층에서는 아래 정합성을 추가로 검증한다.

| 검증 | 실패 시 권장 ExceptionCode |
|---|---|
| 요청 주문 ID와 저장 주문 ID 일치 여부 | `NOT_MATCH_ORDER_ID` |
| 요청 사용자와 주문 소유자 일치 여부 | `NOT_MATCH_ORDERED_SUB` |
| 요청 멱등성 키와 저장 멱등성 키 일치 여부 | `NOT_MATCH_IDEMPOTENCY_KEY` |
| 요청 상품 ID와 저장 주문 상품 ID 일치 여부 | `NOT_MATCH_REQUEST_ORDER_AND_PRODUCT` |
| 저장 주문 상품 ID와 ProductSnapshot ID 일치 여부 | `NOT_MATCH_REQUEST_ORDER_AND_PRODUCT` |
| 요청 수량과 저장 주문 수량 일치 여부 | `NOT_MATCH_ORDER_QUANTITY` |
| 상품 가격 * 수량과 요청 결제 금액 일치 여부 | `NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE` |
| 삭제된 주문 수정 요청 여부 | `NOT_ALLOWED_TO_UPDATE_DELETED_ORDER` |
| 수정 가능 상태 여부 | `NOT_ALLOWED_TO_UPDATE_ORDER` |
| 알 수 없는 주문 상태 | `NOT_FOUND_STATUS` |

### 4.8 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "orderId": "order-001",
    "productId": "product-001",
    "quantity": 2,
    "productOwnerSub": null,
    "orderedSub": null,
    "idempotencyKey": "idem-001",
    "orderStatus": "PAYMENT_PENDING",
    "expiresAt": "2026-06-02T00:00:00Z"
  }
}
```

---

## 5. 주문 취소 API

### 5.1 기본 정보

```http
PATCH /v1/orders/{orderId}/cancel
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `cancel-orders-adapters` |
| Handler | `CancelOrderHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<CancelOrderResponse>` |

### 5.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `orderId` | String | 필수 | 취소할 주문 ID |

### 5.3 요청 Body

```json
{
  "productId": "product-001",
  "idempotencyKey": "idem-001",
  "reasonCode": "CHANGE_MIND",
  "reason": "단순 변심"
}
```

### 5.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productId` | String | 필수 | 상품 ID |
| `idempotencyKey` | String | 필수 | 멱등 키 |
| `reasonCode` | String | 선택 | 취소 사유 코드 |
| `reason` | String | 선택 | 취소 사유 |

### 5.5 검증 조건

| 필드 | 조건 |
|---|---|
| `productId` | blank 불가 |
| `idempotencyKey` | blank 불가, 8자 이상 128자 이하, 정규식 `^[A-Za-z0-9._:-]+$` |
| `reasonCode` | 32자 이하 |
| `reason` | 255자 이하 |

### 5.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "orderId": "order-001",
    "productId": "product-001",
    "quantity": 2,
    "productOwnerSub": "seller-sub-001",
    "orderedSub": "buyer-sub-001",
    "idempotencyKey": "idem-001",
    "orderStatus": "CANCELLED"
  }
}
```

---

## 6. 주문 환불 API

### 6.1 기본 정보

```http
PATCH /v1/orders/{orderId}/refund
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `refund-order-adapters` |
| Handler | `RefundOrderHandler` |
| 인증 | 필요 |
| 요청 Body | JSON |
| 응답 Body | `StandardResponse<RefundOrderResponse>` |

### 6.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `orderId` | String | 필수 | 환불할 주문 ID |

### 6.3 요청 Body

```json
{
  "productId": "product-001",
  "idempotencyKey": "idem-001",
  "paymentKey": "payment-key-001",
  "reasonCode": "DEFECTIVE_PRODUCT",
  "reason": "상품에 문제가 있습니다."
}
```

### 6.4 요청 필드

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `productId` | String | 필수 | 상품 ID |
| `idempotencyKey` | String | 필수 | 멱등 키 |
| `paymentKey` | String | 필수 | 결제 키 |
| `reasonCode` | String | 선택 | 환불 사유 코드 |
| `reason` | String | 선택 | 환불 사유 |

### 6.5 검증 조건

| 필드 | 조건 |
|---|---|
| `productId` | blank 불가 |
| `idempotencyKey` | blank 불가, 8자 이상 128자 이하, 정규식 `^[A-Za-z0-9._:-]+$` |
| `paymentKey` | blank 불가 |
| `reasonCode` | 32자 이하 |
| `reason` | 255자 이하 |

### 6.6 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "orderId": "order-001",
    "outboxId": null,
    "productId": "product-001",
    "idempotencyKey": "idem-001",
    "status": "REFUNDED"
  }
}
```

---

## 7. 주문 단건 조회 API

### 7.1 기본 정보

```http
GET /v1/orders/{id}
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `get-order-adapters` |
| Handler | `GetOrderHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<GetOrderResponse>` |

### 7.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 조회할 주문 ID |

### 7.3 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "id": "order-001",
    "productId": "product-001",
    "quantity": 2,
    "orderStatus": "PAYMENT_PENDING",
    "idempotencyKey": "idem-001",
    "totalPrice": 24000,
    "createdAt": "2026-06-02T00:00:00Z",
    "paidAt": null,
    "cancelledAt": null,
    "cancelReason": null,
    "productName": "상품명",
    "productDescription": "상품 설명",
    "productCoverImageKey": "products/cover.png",
    "productOwnerNickname": "seller",
    "recipientName": "홍길동",
    "recipientPhoneNumber": "010-1234-5678",
    "recipientAddress": "서울특별시 ...",
    "shippingMemo": "문 앞에 놓아주세요."
  }
}
```

---

## 8. 내 주문 요약 목록 조회 API

### 8.1 기본 정보

```http
GET /v1/orders/me
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `get-my-order-summary-page-adapters` |
| Handler | `GetMyOrderSummaryPageHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<PageResult<GetMyOrderResult>>` |

### 8.2 QueryString Parameters

```http
GET /v1/orders/me?cursor=xxx&size=20&status=PAYMENT_PENDING
```

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `cursor` | String | 선택 | 커서 기반 페이지 조회용 cursor |
| `size` | Number | 선택 | 페이지 크기 |
| `status` | String | 선택 | 주문 상태 |

### 8.3 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "order-001",
        "productId": "product-001",
        "quantity": 2,
        "productOwnerNickname": "seller",
        "orderStatus": "PAYMENT_PENDING",
        "totalPrice": 24000,
        "createdAt": "2026-06-02T00:00:00Z",
        "paidAt": null,
        "cancelledAt": null,
        "cancelReason": null,
        "paymentProvider": "TOSS",
        "paymentMethod": "CARD",
        "productCoverImageKey": "products/cover.png"
      }
    ],
    "nextCursor": "next-cursor-value",
    "hasNext": true
  }
}
```

### 8.4 응답 Item 필드

| 필드 | 타입 | 설명 |
|---|---:|---|
| `id` | String | 주문 ID |
| `productId` | String | 상품 ID |
| `quantity` | Long | 주문 수량 |
| `productOwnerNickname` | String | 상품 판매자 닉네임 |
| `orderStatus` | String | 주문 상태 코드 |
| `totalPrice` | BigDecimal | 총 주문 금액 |
| `createdAt` | String | 주문 생성 시각 |
| `paidAt` | String | 결제 완료 시각. 없으면 null |
| `cancelledAt` | String | 취소 시각. 없으면 null |
| `cancelReason` | String | 취소 사유 코드. 없으면 null |
| `paymentProvider` | String | 결제 제공자 |
| `paymentMethod` | String | 결제 수단 |
| `productCoverImageKey` | String | 상품 대표 이미지 S3 Key |

---

## 9. 내 상품 주문 요약 목록 조회 API

### 9.1 기본 정보

```http
GET /v1/orders/summarized
```

| 항목 | 값                                                       |
|---|---------------------------------------------------------|
| Lambda Function Name | `get-my-item-order-summary-page-adapters`               |
| Handler | `GetMyItemOrderSummaryPageHandler`                      |
| 인증 | 필요                                                      |
| 요청 Body | 없음                                                      |
| 응답 Body | `StandardResponse<PageResult<GetMyProductOrderResult>>` |

### 9.2 QueryString Parameters

```http
GET /v1/orders/summarized?cursor=xxx&size=20&status=PAYMENT_PENDING
```

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `cursor` | String | 선택 | 커서 기반 페이지 조회용 cursor |
| `size` | Number | 선택 | 페이지 크기 |
| `status` | String | 선택 | 주문 상태 |

### 9.3 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "order-001",
        "productId": "product-001",
        "quantity": 2,
        "productOwnerNickname": "seller",
        "orderStatus": "PAYMENT_PENDING",
        "totalPrice": 24000,
        "createdAt": "2026-06-02T00:00:00Z",
        "paidAt": null,
        "cancelledAt": null,
        "cancelReason": null,
        "paymentProvider": "TOSS",
        "paymentMethod": "CARD",
        "productCoverImageKey": "products/cover.png"
      }
    ],
    "nextCursor": "next-cursor-value",
    "hasNext": true
  }
}
```

### 9.4 응답 Item 필드

| 필드 | 타입 | 설명 |
|---|---:|---|
| `id` | String | 주문 ID |
| `productId` | String | 상품 ID |
| `quantity` | Long | 주문 수량 |
| `productOwnerNickname` | String | 상품 판매자 닉네임 |
| `orderStatus` | String | 주문 상태 코드 |
| `totalPrice` | BigDecimal | 총 주문 금액 |
| `createdAt` | String | 주문 생성 시각 |
| `paidAt` | String | 결제 완료 시각. 없으면 null |
| `cancelledAt` | String | 취소 시각. 없으면 null |
| `cancelReason` | String | 취소 사유 코드. 없으면 null |
| `paymentProvider` | String | 결제 제공자 |
| `paymentMethod` | String | 결제 수단 |
| `productCoverImageKey` | String | 상품 대표 이미지 S3 Key |

---

## 10. 주문 소프트 삭제 API

### 10.1 기본 정보

```http
PATCH /v1/orders/{id}/soft-delete
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `soft-delete-orders-adapters` |
| Handler | `SoftDeleteOrderHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | 없음 |

### 10.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 소프트 삭제할 주문 ID |

### 10.3 성공 응답

```http
204 No Content
```

---

## 11. 주문 복구 API

### 11.1 기본 정보

```http
PATCH /v1/orders/{id}/restore
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `restore-orders-adapters` |
| Handler | `RestoreOrderHandler` |
| 인증 | 필요 |
| 요청 Body | 없음 |
| 응답 Body | 없음 |

### 11.2 Path Parameter

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---:|---:|---|
| `id` | String | 필수 | 복구할 주문 ID |

### 11.3 성공 응답

```http
204 No Content
```

---

## 12. 주문 헬스 체크 API

### 12.1 기본 정보

```http
GET /v1/orders/health
```

| 항목 | 값 |
|---|---|
| Lambda Function Name | `health-check-order-adapters` |
| Handler | `HealthCheckOrderHandler` |
| 인증 | Handler 기준 인증 없음 |
| 요청 Body | 없음 |
| 응답 Body | `StandardResponse<Map<String, Object>>` |

### 12.2 성공 응답 예시

```json
{
  "ok": true,
  "data": {
    "status": "ok",
    "service": "order",
    "env": "dev",
    "ts": "2026-06-02T00:00:00Z"
  }
}
```

---

## 13. 내부 이벤트 Handler

아래 Handler는 HTTP API가 아니라 내부 이벤트 처리용이다.

### 13.1 OrderOutboxStreamHandler

| 항목 | 값 |
|---|---|
| Trigger | DynamoDB Stream |
| Handler | `OrderOutboxStreamHandler` |
| Converter | `OrderOutboxStreamCommandConverter` |
| 역할 | Order Outbox Insert Stream Record를 Queue 발행 Command로 변환하고 Queue 발행 ApplicationService에 위임 |

### 13.2 OrderOutboxConsumerHandler

| 항목 | 값 |
|---|---|
| Trigger | SQS |
| Handler | `OrderOutboxConsumerHandler` |
| Converter | `OrderOutboxConsumeConverter` |
| 역할 | Queue 메시지를 소비하여 Order 후처리 또는 환불 후처리 ApplicationService에 위임 |
| 실패 처리 | 실패한 SQS Message ID를 `SQSBatchResponse.BatchItemFailure`로 반환 |

---

## 14. 권한 요약

| API | 인증 | Handler 기준 권한 체크 |
|---|---:|---|
| `POST /v1/orders/prepare` | 필요 | sub 존재 여부 |
| `POST /v1/orders/from-cart` | 필요 | sub 존재 여부 |
| `PATCH /v1/orders/{id}` | 필요 | sub 존재 여부 |
| `PATCH /v1/orders/{orderId}/cancel` | 필요 | sub 존재 여부 |
| `PATCH /v1/orders/{orderId}/refund` | 필요 | sub 추출은 있으나 현재 Handler 코드 기준 명시적 null 체크 부족 |
| `GET /v1/orders/{id}` | 필요 | sub 존재 여부 |
| `GET /v1/orders/me` | 필요 | sub 존재 여부 |
| `GET /v1/orders/summarized` | 필요 | sub 존재 여부 |
| `PATCH /v1/orders/{id}/soft-delete` | 필요 | sub 존재 여부 |
| `PATCH /v1/orders/{id}/restore` | 필요 | sub 존재 여부 |
| `GET /v1/orders/health` | 없음 | 없음 |

---

## 15. Error Code 요약

`OrderExceptionCode`는 이전 업로드본과 추가 수정 포인트를 기준으로 작성한다.

| Code | HTTP Status | Message |
|---|---:|---|
| `ORDER-001` | 404 | 해당 주문을 찾을 수 없습니다. |
| `ORDER-002` | 400 | 저장된 내역과 요청하신 주문 번호가 일치하지 않습니다. |
| `ORDER-003` | 400 | 저장된 내역과 요청하신 주문 키가 일치하지 않습니다. |
| `ORDER-004` | 400 | 상품 한 개당 가격과 수량을 곱한 값이 총 가격과 일치하지 않습니다. |
| `ORDER-005` | 400 | 상품의 총 가격은 양수여야합니다. |
| `ORDER-006` | 400 | totalPrice는 필수 입력란이고, price 필드보다 항상 커야합니다. |
| `ORDER-007` | 400 | 상품의 상태는 'PAID'만 허용 가능합니다. |
| `ORDER-008` | 400 | 주문을 요청한 사람과 로그인한 사람과 일치하지 않습니다. |
| `ORDER-009` | 400 | 상품의 상태는 'PREPARE'만 허용 가능합니다. |
| `ORDER-010` | 400 | 요청하는 수량은 1 이상이어야 합니다. |
| `ORDER-011` | 400 | 판매 중이지 않은 상품을 주문할 수 없습니다. |
| `ORDER-012` | 400 | 상태가 완료된 주문은 취소할 수 없습니다. |
| `ORDER-013` | 400 | 유효하지 않은 상태입니다. |
| `ORDER-014` | 400 | 'CANCELLED' 상태만 허용 가능합니다. |
| `ORDER-015` | 400 | 재고 락 오류. |
| `ORDER-016` | 409 | 해당 상품의 주문이 존재합니다. |
| `ORDER-017` | 500 | Failed to publish order message to SQS |
| `ORDER-018` | 500 | Failed to json parsing error to SQS |
| `ORDER-019` | 400 | 해당 주문은 미완료 상태입니다. |
| `ORDER-020` | 400 | 해당 주문은 이미 원하는 요청을 진행된 상태입니다. |
| `ORDER-021` | 400 | 요청한 주문의 상품 정보와 저장된 주문의 상품 정보가 일치하지 않습니다. |
| `ORDER-022` | 409 | Prepare Order Conflict |
| `ORDER-023` | 400 | 해당 주문이 없어서 덮어쓰기를 할 수 없습니다. |
| `ORDER-024` | 400 | 해당 주문에는 수령인 필드를 표기해야 주문을 할 수 있습니다. |
| `ORDER-025` | 400 | 해당 주문은 취소할 수 없는 상태입니다. |
| `ORDER-026` | 400 | 선택한 주문 취소 사유는 존재하지 않는 사유입니다. |
| `ORDER-027` | 400 | 존재하지 않는 상태입니다. |
| `ORDER-028` | 400 | 상태가 완료된 주문은 수정이 불가능합니다. |
| `ORDER-029` | 400 | 환불 수치는 0~100까지 설정 가능합니다. |
| `ORDER-030` | 400 | 존재하지 않는 취소 사유 코드입니다. |
| `ORDER-031` | 400 | 존재하지 않는 아웃박스 상태 코드입니다. |
| `ORDER-032` | 400 | 존재하지 않는 아웃박스 타입 코드입니다. |
| `ORDER-033` | 400 | 이미 프로세스 진행 중이거나 이미 작업이 끝난 주문 후처리 작업입니다. |
| `ORDER-034` | 400 | 처리를 할 수 있는 스냅샷이 없습니다. |
| `ORDER-035` | 400 | 조회한 주문과 멱등성 키가 일치하지 않습니다. |
| `ORDER-036` | 403 | 준비된 상태의 주문만 허용됩니다. |
| `ORDER-037` | 403 | 환불이 불가능한 주문 상품에 요청하였습니다. |
| `ORDER-038` | 400 | 사유 코드가 '기타'면, 사유를 작성해야합니다. |
| `ORDER-039` | 400 | 사유 코드는 필수로 작성되어야합니다. |
| `ORDER-040` | 400 | 요청하신 상태와 일치하지 않습니다. |
| `ORDER-041` | 400 | 이미 요청한 주문은 삭제되었거나 재활성화되어있는 상태입니다. |
| `ORDER-042` | 400 | 잘못된 페이지 커서입니다. |
| `ORDER-043` | 400 | 요청한 주문 수량과 저장된 주문 수량이 일치하지 않습니다. |
| `ORDER-044` | 400 | 삭제된 주문은 수정할 수 없습니다. |

---

## 16. 정리 포인트

현재 Order API는 크게 네 그룹으로 나뉜다.

### 16.1 주문 준비/생성 계열

- `POST /v1/orders/prepare`
- `POST /v1/orders/from-cart`

### 16.2 주문 결제/상태 변경 계열

- `PATCH /v1/orders/{id}`
- `PATCH /v1/orders/{orderId}/cancel`
- `PATCH /v1/orders/{orderId}/refund`

### 16.3 주문 조회 계열

- `GET /v1/orders/{id}`
- `GET /v1/orders/me`
- `GET /v1/orders/summarized`

### 16.4 주문 삭제/복구/운영 계열

- `PATCH /v1/orders/{id}/soft-delete`
- `PATCH /v1/orders/{id}/restore`
- `GET /v1/orders/health`

### 16.5 내부 이벤트 계열

- `OrderOutboxStreamHandler`
- `OrderOutboxConsumerHandler`

---

## 17. 목록 조회 응답 필드 요약

목록 조회 응답은 현재 `GetMyOrderResult`, `GetMyProductOrderResult` 기준으로 작성한다.

- `GET /v1/orders/me`: `PageResult<GetMyOrderResult>`
- `GET /v1/orders/summarized`: `PageResult<GetMyProductOrderResult>`
