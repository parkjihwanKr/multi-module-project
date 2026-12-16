# 프로모션 페이지용·모바일용 이미지

## 제출 계약

일러스트레이터가 `POST /v1/uploads/presign`에 `PROMOTION_SUBMIT_FINAL_IMAGE`를 요청한다.
`files`는 서로 다른 `clientFileId`를 가진 `promotion-image` 파일 두 개이며,
`workflowPayload`는 다음 JSON을 문자열로 전달한다.

```json
{
  "promotionId": "promotion-id",
  "promotionImageClientFileId": "desktop-file",
  "mobilePromotionImageClientFileId": "mobile-file"
}
```

프론트는 페이지용 최대 1180 × 430px, 모바일용 최대 520 × 520px의 PNG/JPEG/WEBP를 선택한다.
각각 presigned PUT을 완료하면 기존 파일 outbox가 모든 객체의 업로드 완료를 확인한다.
실제 S3 키·MIME·크기는 presign 결과에서 바인딩하며 클라이언트가 지정한 저장 키를 신뢰하지 않는다.
두 파일 모두 공개 파일 저장소에 `PROMOTION_IMAGE`로 등록된다.

## 저장·승인·노출

- 기존 페이지용 필드 `Promotion.imageRef`를 유지하고 `mobileImageRef`를 추가한다.
- 최종안 제출은 두 이미지 참조와 `FINALS_PENDING → FINALS_REQUESTER_PENDING` 전이를 한 번의 조건부 갱신으로 저장한다.
- 요청자·관리자 검수 화면은 두 이미지를 함께 표시한다.
- 관리자 최종 승인 트랜잭션에서 두 이미지 상태도 `APPROVED`로 갱신한다.
- 배너 스케줄러는 활성 `MAIN_BANNER`와 `TIME_SALE`을 manifest에 전달한다.
- 공용 JSON 버킷의 `promotion/main-banner-promotion.json`에는 기존 `imageKey`와 신규 `mobileImageKey`가 포함된다.
- 메인 화면은 520px 이하에서 `<picture>`의 모바일 source를 사용한다. 이미지 높이는 원본 비율을 따라간다.

## 호환성과 배포

기존 DynamoDB 항목에 `mobileImageRef`가 없으면 null로 읽는다. 이전에 큐에 쌓인 단일 이미지
이벤트와 기존 export 호출도 처리한다. 신규 presign 요청에서는 이미지 두 장이 필수다.
모바일 이미지가 없는 기존 manifest·고정 안내 배너는 페이지용 이미지로 표시한다.

파일 presign/consumer, promotion 조회·최종 승인·스케줄러 Lambda와 프론트를 함께 배포해야 한다.
먼저 백엔드의 두 이미지 처리·조회 지원을 배포한 뒤 신규 프론트를 배포한다.
이 변경 자체는 AWS 리소스 변경이나 실제 업로드·배포를 수행하지 않는다.
