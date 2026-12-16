# 고객센터·공개 가이드의 Client/Server 근거

가이드 보완 작업에서는 기존 통합 가이드와 공개 분야별 가이드에 밈·이모지·밈모지, 프로모션·검색 부스트·타임세일, 초안·최종안·검수의 뜻을 보완했다. 기능별 정책은 기존 안내를 유지한다. 밈모지 요청의 문구·상황 설명은 `features/memeemojis/components/MemeEmojiRequestSection.tsx`의 요청 입력 안내와 대조했다.

검토 대상은 `chatbot/knowledge/guides/shopping-guide.txt`와 공개 페이지 `/posts/memeowhub-guide`이다. 기존 파일명 `shopping-guide-sources.md`를 유지한다.
아래 경로는 frontend 저장소 `prod-frontend/src/` 기준이다. 화면 문구뿐 아니라 실제 라우팅과 요청 연결을 대조했다. 프론트엔드 변경이 배포된 사이트와 항상 동일하다고 보장하지 않으므로, 다음 갱신 시에도 해당 소스를 재확인한다.

| 안내 주제 | 확인한 파일 |
| --- | --- |
| 가이드 아이콘의 의미 | `asset/icon/common/guideline.svg`, `common/CautionModalBase.tsx`, `common/CautionModal.tsx` |
| 로그인·제공자 활성 상태 | `components/header/UserAction.tsx`, `components/header/LoginAction.tsx`, `features/auth/pages/LoginPage.tsx` |
| 최초 프로필·테스트 환경·안내 숨김 | `features/home/components/TestEnvironmentNoticeModal.tsx` |
| 기본 FAQ·타임세일·장바구니·결제 오류 | `features/customer-support/constants/supportQuestions.ts` |
| 봇 기능 선택·기록·개인정보·추천 범위 | `features/customer-support/constants/chatbotGuidelines.ts`, `features/customer-support/components/CustomerSupportWidget.tsx`, `features/customer-support/components/ChatbotConversation.tsx`, `features/customer-support/api/recommendProducts.ts` |
| 전체 도메인 가이드 | `constants/domainGuides.ts`, `features/posts/pages/MeMeowHubGuidePage.tsx` |
| 제목 검색과 필터 | `components/header/SearchForm.tsx`, `components/hooks/useSearchForm.ts`, `features/search/api/searchProducts.ts` |
| 상품 초안·재고 수정 제한·등록 주의사항 | `common/pages/ItemCreateDraftPage.tsx`, `features/products/components/ProductDraftCreateSuccessModal.tsx` |
| 카테고리별 색상·사이즈 정책 | `features/products/constants/productOptionPolicies.ts` |
| 옵션 재고 화면 | `components/StockAvailabilityModal.tsx` |
| 구매 확정과 주문 목록 삭제 안내 | `features/orders/components/OrderCompleteConfirmModal.tsx`, `features/orders/components/OrderDeleteConfirmModal.tsx` |
| 상품 환불 화면·API 연결 | `features/refund/components/RefundPage.tsx`, `features/refund/constants/refund.ts`, `features/orders/refund/hooks/useOrderRefund.ts` |
| 후기·평점·숨김·이의 정책 | `features/products/components/CatalogCommentsPanel.tsx` |
| 밈 이름·설명·2차 가공·상업적 이용 | `features/memes/pages/MemeCreatePage.tsx` |
| 밈모지 요청·콘텐츠 정책 | `features/memeemojis/pages/MemeEmojiCautionPage.tsx`, `features/memeemojis/pages/MemeEmojiCreatePage.tsx`, `features/memeemojis/components/MemeEmojiCreateHeader.tsx`, `features/memeemojis/components/MemeEmojiRequestSection.tsx` |
| 이모지 상세와 이용 권한 | `features/memeemojis/components/EmojiInfoModal.tsx`, `App.tsx` |
| 밈모지 환불 화면의 연결 한계 | `features/memeemojis/pages/MemeEmojiRefundPage.tsx` |
| 프로모션 등록·검수·기간 | `features/promotions/pages/PromotionCreatePage.tsx`, `features/promotions/components/PromotionScheduleModal.tsx`, `features/promotions/components/PromotionPeriodValidationModal.tsx` |
| 프로모션 비용·타임세일 안내 | `features/promotions/constants/promotionCreate.ts`, `features/promotions/hooks/usePromotionCreateForm.ts` |
| 프로모션 동의·수량·취소 제한 | `features/promotions/components/PromotionTermsAgreementModal.tsx`, `features/promotions/components/PromotionRegisterConfirmModal.tsx`, `features/promotions/components/PromotionRegistrationBlockedModal.tsx` |
| 프로모션 수정·삭제·환불 안내 | `features/promotions/pages/MyPromotionsPage.tsx`, `features/promotions/components/PromotionDeleteConfirmModal.tsx`, `features/promotions/refund/constants/promotionRefund.ts` |
| 커뮤니티·관리자 운영 가이드 | `constants/domainGuides.ts` |
| 회원 탈퇴 확인 | `features/users/components/WithdrawUserModal.tsx` |
| 약관 링크·연락처·화면 연결 여부 | `components/MainFooter.tsx`, `App.tsx`, `components/NotImplementedModal.tsx` |

## 공개 가이드 구성과 책임 구분

공개 가이드 첫 화면은 `components/DomainHubPage.tsx`를 재사용한다. 공통·상품·주문/결제/환불·밈·이모지/밈모지·프로모션·커뮤니티·관리자 카드에서 분야를 선택한다. `?category=product`처럼 URL에 선택값을 남겨 직접 열기와 뒤로 가기를 지원한다. 상세는 `components/DomainGuidePage.tsx`를 사용하고 `constants/domainGuides.ts`의 내용을 기존 `/products/guide`, `/orders/guide` 등과 공유한다.

Client는 화면·입력 보조·요청·결과 표시를 담당하고, Server는 인증·소유권·현재 상태·가격·재고 등 최종 정책을 검증한다. 메뉴 노출, 버튼 활성화, 확인 모달, 브라우저 저장값만으로 권한이나 처리 완료를 보장하지 않는다. Server 정책이 있어도 Client가 API를 호출하지 않는 화면은 완료된 기능으로 안내하지 않는다.

| 분야 | Client 책임과 근거 | Server 책임과 근거 | 공개 안내 기준 |
| --- | --- | --- | --- |
| 로그인·프로필 | `components/header/LoginAction.tsx`, `features/auth/pages/LoginPage.tsx`, `features/home/components/TestEnvironmentNoticeModal.tsx`: 로그인 선택과 프로필 입력 안내 | 세션 인증과 도메인별 역할·소유권 검증 | Kakao 활성화와 최초 프로필 절차를 안내하되 프로필 저장을 관리자 권한 부여로 설명하지 않음 |
| 상품명·추천 검색 | `features/search/api/searchProducts.ts`, `features/customer-support/api/recommendProducts.ts`: 조건·커서 전달과 후보 표시 | `commerce-catalog/.../CatalogTitleSimilarityPolicy.java`, `chatbot/app/.../ChatbotIndexApplicationServiceImplV1.java`, `commerce-catalog/.../ChatbotCatalogQueryDdbAdapterV1.java`: 이름/의미 검색 구분과 공개·검색 허용·판매 중/예정 상태 검증 | 이름은 상단 검색, 특징·용도는 추천으로 구분. 반영 지연과 빈 페이지 가능성 안내 |
| 상품 초안·옵션 | `common/pages/ItemCreateDraftPage.tsx`, `features/products/constants/productOptionPolicies.ts`: 필수 입력·옵션 선택·주의사항 표시 | product app 정책과 domain 검증: 중복·권한·기간·검수 상태 검증 | 초안 저장과 검수 승인·판매 시작 구분 |
| 장바구니·주문 준비 | 옵션·수량·배송지 입력과 재고 표시 | `cart/app/.../CreateCartPolicyImplV1.java`: 판매 중 검증. `order/app/order-prepare-policy-app/.../PrepareOrderPolicyImplV1.java`: 서버 가격 계산·수량·배송정보·15분 준비 기준·예약 조립 | 장바구니 담기와 재고 예약 구분, 최종 금액 확인 |
| 구매 확정·환불 | `features/orders/components/OrderCompleteConfirmModal.tsx`, `features/orders/refund/hooks/useOrderRefund.ts`: 확인 모달과 실제 요청 결과 처리 | `order/app/order-refund-app/.../RefundOrderPolicyImplV1.java`: 주문자·대상·유형·환불 상태 검증 | 구매 확정과 환불 제한을 안내하되 법률상 권리나 지급 기한을 단정하지 않음 |
| 이모지·밈모지 | 주의사항·제작 요청·단계별 화면. `features/memeemojis/pages/MemeEmojiRefundPage.tsx`는 제출 후 목록 이동만 수행 | emoji/meme-emoji app 정책: 가공 권한·소유권·담당자·상태·제작 횟수 검증 | 제작 요청·제출·최종 승인 구분. 미연결 환불 화면을 접수 완료로 표현하지 않음 |
| 프로모션 | `features/promotions/constants/promotionCreate.ts`와 기간 선택·동의 화면: 예상 비용 표시와 요청 구성 | `promotion/app/promotion-register-app/.../RegisterPromotionPolicyImplV1.java`: 기간·시점·유형·한도·비용 등 정책 검증 | 일반 주간과 하루 타임세일 구분. 예상 비용·신청·검수·노출·환불 완료 구분 |
| 게시글·댓글·리액션 | 작성·수정 화면과 결과 표시 | post/comment/reaction app 정책: 접근 대상·작성자/관리자 권한·삭제 상태·중복 검증 | 메뉴나 버튼 노출만으로 작업 권한을 보장하지 않음 |
| 고객센터·대화 기록 | `features/customer-support/utils/chatHistory.ts`, `features/customer-support/components/ChatbotConversation.tsx`: 모드별 sessionStorage 최근 100개, 현재 질문 전송 | `chatbot/infra/.../ChatbotKnowledgeServiceImplV1.java`: 공개 안내 KB 답변 생성과 실패 처리 | 브라우저 기록과 AI 기억 구분. 개인 주문 조회·취소 대행으로 설명하지 않음 |

가이드 갱신에서는 위 화면·정책 연결과 가이드 분류를 재확인했다. 아래 전체 도메인 감사 내역은 별도 검증 기록이다. 사이트 배포·S3 업로드·안내 KB ingestion은 이번 문구 수정에 포함하지 않았다.

## 자료의 한계와 구분

- `guideline.svg`는 텍스트 안내문이 아닌 공통 아이콘이다. 아이콘을 사용하는 화면에서 실제 모달과 정책 상수를 추적했다.
- `/terms`, `/privacy`, `/guide`, `/support`는 푸터 링크만 있고 현재 `App.tsx`에 본문 라우트가 없다. 법적 약관·개인정보처리방침을 새로 작성하거나 보관 기간·환불 기한을 추정하지 않았다.
- 푸터의 예시 사업자·전화번호·`.example` 이메일과 테스트 모달의 마스킹 이메일은 실제 문의처로 전재하지 않았다.
- 밈모지 환불 화면은 제출 시 목록 이동만 한다. 상품 환불의 실제 API 연결과 구분했다.
- 구매 확정 후 환불 제한은 현재 확인 모달의 안내로 서술했다. 모든 상황의 법률상 환불 권리를 단정하지 않는다.
- 일반 프로모션의 주간 안내와 TIME_SALE의 하루 행사 안내가 혼재하므로 문서에서 구분했다. 금액과 실제 확정 기간은 신청 화면에서 다시 확인하도록 했다.
- 고객센터 AI와 상품 추천의 역할, 대화 기록 100개 제한과 이전 대화 미전달을 각각 기재했다.

## 배포 반영

`shopping-guide.txt`와 기존 `.metadata.json`을 안내 데이터 소스의 실제 S3 prefix에 함께 업로드한 뒤, 안내 KB의 ingestion이 COMPLETE인지 확인해야 한다. 상품 KB에는 안내 문서를 색인하지 않는다. 기존 `bootstrap-index.py`는 안내 업로드와 상품 재색인을 함께 하므로 안내만 수정하는 경우 전체 상품 큐를 다시 발행할 필요는 없다.

이전 환경 점검에서는 ap-northeast-2에는 `chatbot-product-dev`만 남아 있었고 안내 KB 및 활성 chatbot 스택은 없었다. 안내 문서를 보존된 기존 S3 버킷에 갱신하더라도, 안내 KB를 복구·배포하여 데이터 소스를 연결하기 전까지 챗봇 검색 반영 완료를 의미하지 않는다.

프론트엔드 기반 최초 갱신은 기존 `memeowhub-chatbot-*-ap-northeast-2-dev` 버킷의 `guides/shopping-guide.txt`와 `.metadata.json`에 반영했다. 이후 백엔드 정책·클라이언트 오류 검토를 반영한 최종 54개 주제를 다시 업로드하고 다운로드 SHA-256 일치를 확인했다. 안내 KB가 없으므로 ingestion과 실제 답변 검증은 실행하지 않았다. HTTP 상태 변경 코드는 AWS에 배포하지 않았다.

## 백엔드 정책·예외 코드 추가 검토

전체 20개 도메인의 app 정책·domain ExceptionCode 관련 파일 163개를 검토하고 공통 GlobalExceptionCode를 함께 점검했다. 총 21개 enum의 상수 427개를 확인했다. [HTTP 상태 검토와 변경 내역](exception-http-status-audit.md)에 도메인별 범위·상태 변경·코드 간 불일치를 기록했다.

| 추가한 안내 | 주요 근거 |
| --- | --- |
| 클라이언트 오류별 조치·닉네임·이메일·역할 | `user/domain/user-domain/.../UserExceptionCode.java`, `user/app/user-app/.../PatchUserPolicyImplV1.java` |
| 파일 업로드 입력·접근 오류 | `file/domain/file-domain/.../FileExceptionCode.java` |
| 상품 가격·태그·대표 이미지·검수·삭제 | `product/domain/product-domain/.../ProductExceptionCode.java`, `product/app/product-crud-app/.../policy`, `product/app/product-app/.../policy` |
| 장바구니 판매 상태·소유권·최대 삭제 수 | `cart/app/cart-app/.../policy`, `cart/domain/cart-domain/.../CartExceptionCode.java` |
| 주문 수량·배송지·가격 변경·준비 만료 | `order/app/order-prepare-policy-app/.../PrepareOrderPolicyImplV1.java`, `order/app/order-create-app/.../CheckoutOrderPolicyImplV1.java` |
| 주문 취소·환불·삭제 상태 | `order/app/order-cancel-app/.../CancelOrderPolicyImplV1.java`, `order/app/order-refund-app/.../RefundOrderPolicyImplV1.java`, `order/domain/order-domain/.../OrderStatus.java` |
| 재고·예약 오류·결제 중복·금액 | `inventory/domain/inventory-domain/.../InventoryExceptionCode.java`, `reservation/domain/reservation-domain/.../InventoryReservationExceptionCode.java`, `payment/app/payment-app/.../ConfirmPaymentPolicyImplV1.java` |
| 이모지·밈모지의 단계·소유권·제작 횟수·환불 | `emoji/app/emoji-app/.../policy`, `meme-emoji/app/meme-emoji-app/.../policy`, 각 도메인의 ExceptionCode |
| 게시글·댓글·답글·리액션 권한 | `post/app/post-app/.../policy`, `comment/app/comment-app/.../policy`, `reaction/app/reaction-app/.../policy`, `meme/domain/meme-domain/.../MemeExceptionCode.java` |
| 프로모션 기간·판매 기간·비용·수정·삭제 | `promotion/app/promotion-register-app/.../RegisterPromotionPolicyImplV1.java`, `promotion/app/promotion-app/.../policy`, `promotion/domain/promotion-domain/.../PromotionStatus.java` |
| 알림·세션·검색·챗봇 입력 오류 | notification/session/commerce-catalog/chatbot의 ExceptionCode 및 `commerce-catalog/app/commerce-catalog-search-app/.../policy` |

서버 구성·저장소·Outbox·키 암호화 오류와 내부 정리 기준은 사용자 정책으로 복사하지 않았다. 정책 클래스가 존재해도 해당 프론트 기능이 구현되어 있다는 뜻은 아니며, 실제 API 연결 여부를 함께 표기했다.
