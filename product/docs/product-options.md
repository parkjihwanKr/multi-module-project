# 상품 색상·사이즈 리스트 계약

상품의 `color`, `size` 필드명은 유지하고 값은 문자열 배열로 전달한다. 각 원소는 기존 `ProductColor`, `ProductSize` enum 코드이며, 배열의 항목 개수에 별도 상한을 두지 않는다. 생략한 옵션은 빈 리스트로 저장한다.

`POST /v1/uploads/presign`에서 `product-image`를 업로드하고 `workflowType: "PRODUCT_DRAFT_CREATE"`를 지정할 때는 `workflowPayload` JSON 문자열 내부에 다음 값을 포함한다.

```json
{
  "color": ["BLACK", "WHITE", "BLUE"],
  "size": ["S", "M", "L"]
}
```

이 예시는 workflowPayload의 옵션 필드만 표시한다. 상품 정보, 판매 기간, 업로드 파일 연결 필드는 기존 계약대로 함께 전달한다. 파일 메타의 `files[].size`는 업로드 파일 바이트 수이므로 숫자 타입을 유지한다.

- Presign 단계에서 배열 및 문자열 원소 형식을 검증하고 FileOutbox에 배열을 보존한다.
- FileEventApplicationServiceImplV1은 배열을 상품 생성 command 및 카탈로그 outbox payload로 전달한다.
- 상품과 카탈로그 DynamoDB의 `color`, `size` 속성은 `L` 타입으로 저장한다.
- 상품 생성·수정 요청과 상품·카탈로그 조회 및 검색 응답도 배열 타입을 사용한다.
- 기존 DynamoDB `S` 타입 속성과 이미 큐에 들어간 단일 문자열 이벤트는 한 항목짜리 리스트로 읽는다. 신규 presign 요청은 배열을 사용한다.

항목 개수 제한을 없애더라도 HTTP 요청, DynamoDB item, 큐 메시지의 기존 전체 크기 제한은 적용된다.
