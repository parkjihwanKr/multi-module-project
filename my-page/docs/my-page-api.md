# 마이페이지 조회 API

`GET /v1/my-page`

`MyPage.tsx`에서 호출하는 인증 사용자 전용 조회 API다. 기존 세션 authorizer가 전달한 `sub`를 사용하며 body, query string의 사용자 식별자는 사용하지 않는다. GET 요청 DTO는 만들지 않는다.

## 조회 흐름

1. `GetMyPageHandler`가 authorizer의 `sub`를 추출한다.
2. `GetMyPageRequest` 생성 시 필수 식별자를 검증한다.
3. `MyPageApplicationServiceImplV1`이 사용자 export port로 프로필을 조회한다.
4. 장바구니, 상품, 프로모션, 이모지, 밈모지 export port로 사용자별 수를 조회한다.
5. 주문 export port로 주문 상태별 요약과 생성일 내림차순 최근 주문 최대 6건을 조회한다.
6. 명시적인 응답 객체로 변환한 뒤 `StandardResponse<GetMyPageResponse>`로 반환한다.

## 화면 데이터 매핑

| 화면 | 응답 필드 |
| --- | --- |
| 프로필 | `sub`, `nickname`, `role`, `name`, `phoneNumber`, `email`, `address` |
| 주문 수 | `orderSummaryHistorySnapshot.totalCount` |
| 장바구니 수 | `myCartTotalCount` |
| 내 상품 / 판매자 등록 상품 수 | `myProductTotalCount` |
| 프로모션 수 | `myPromotionTotalCount` |
| 이모지/밈모지 수 | `myEmojiTotalCount + myMemeEmojiTotalCount` |
| 최근 주문 | `orderSummaryHistorySnapshot.histories` |

`role`은 프론트 `UserRole` 계약에 맞춰 `USER`, `ADMIN`, `SELLER`, `ILLUSTRATOR` 중 하나로 반환한다.

주문 요약에는 `totalCount`, `prepareCount`, `paymentPendingCount`, `paidCount`, `shippingCount`, `completedCount`, `rejectedCount`, `refundingCount`, `cancelledCount`, `refundedCount`, `deletedCount`, `updatedAt`, `histories`를 포함한다. 요약이 없으면 모든 수는 0이고 이력은 빈 배열이다. `updatedAt`은 요약 생성 전 생략될 수 있다.

주문 이력은 `id`, `orderedSub`, `orderType`, `targetId`, `itemName`, `itemCoverImageKey`, `status`, `totalPrice`, `quantity`, `createdAt`, `paidAt`, `updatedAt`을 명시적으로 반환한다. 금액은 정밀도를 유지하는 문자열, 날짜는 ISO-8601 문자열, 상태와 주문 종류는 문자열이다. 공통 JSON 설정은 null 필드를 생략하므로 결제 전 `paidAt`과 이미지 미등록 시 `itemCoverImageKey`는 생략될 수 있다.

## 오류 및 빈 결과

- authorizer 식별자 없음: 403, 공통 인증 오류 응답.
- 사용자 없음 또는 도메인 조회 실패: 해당 `BusinessException.status`와 오류 코드 반환.
- 잘못된 입력: 400.
- 예상하지 못한 실패: 500, 한글 조회 실패 메시지.
- 기존 BC의 요약 레코드가 없는 경우 해당 조회 포트가 0을 반환한다.
- DynamoDB 조회 실패를 성공 응답의 0으로 바꾸지 않는다.

## 별도 데이터 계약이 필요한 화면 요소

현재 `MyPageSellerActivity`의 최근 30일 프로모션 조회수·판매수·매출과 `MyPageSecurityPanel`의 2단계 인증·최근 로그인은 프론트 고정 표시값이다. 기존 export port에 해당 기간 집계와 보안 조회 계약이 없어 이 API에 임의의 성과·보안 값을 추가하지 않는다. 실제 연동하려면 프로모션 성과 집계 및 인증/로그인 이력 조회 계약을 먼저 정의해야 한다.

배너, 상품 관리/프로필 수정/회원 탈퇴 버튼은 별도 이동 또는 변경 API이며 조회 데이터가 아니다. 프론트의 API 실패 시 mock 표시 동작도 유지한다.

## 배포 및 검증

- Lambda: `GetMyPageHandler::handleRequest`
- CloudFormation: `infra/cfn/mypage/mypage.yml`
- fatJar: `:my-page:adapters:lambda-my-page-adapters:shadowJar`
- 테스트: `:my-page:app:my-page-app:test`, `:my-page:adapters:lambda-my-page-adapters:test`

로컬 테스트는 인증 식별자 위조 방지, 응답 직렬화, 빈 주문, 도메인 HTTP 상태, BC 조회 조합을 검증한다. 실제 AWS 배포 및 운영 데이터 검증은 별도로 수행한다.
