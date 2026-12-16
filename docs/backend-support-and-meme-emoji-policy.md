# AI 고객센터 메뉴 안내와 밈모지 승인 정책

프론트엔드·백엔드 작업 트리와 공개 법령 자료를 확인했다. 운영 환경의 배포본과 실제 응답은 확인 범위에 포함하지 않았다.

## 1. AI 고객센터 안내와 상세 메뉴 연결

> 첫 방문자는 로그인 없이 미야오봇에서 서비스 이용 방법과 메뉴 위치를 질문할 수 있습니다. 고객센터는 공개 이용 가이드를 검색해 근거가 있는 답변을 표시합니다. 메뉴 위치는 텍스트로 안내하며, 상품 추천 모드에서는 결과 카드를 선택해 상품 상세 화면으로 이동할 수 있습니다.

### 현행 구현

| 구간 | 프론트엔드 | 백엔드 |
| --- | --- | --- |
| 첫 방문과 FAQ | 앱 공통 영역의 `CustomerSupportWidget`에서 FAQ와 고객센터 채팅을 연다. FAQ는 `supportQuestions.ts`에 정의한 답변을 화면에 바로 표시한다. | AI 질의에는 Gateway 세션 인가가 없는 고객센터 경로를 사용한다. |
| 이용 방법 질의 | 채팅에 입력한 현재 질문을 `POST /v1/chatbots/support/messages`에 `{ message, mode: "GUIDE" }`로 보낸다. | Lambda가 요청을 검증한다. 일반 안내 질문은 S3에 올린 안내 문서를 색인한 Bedrock Knowledge Base에서 의미 검색과 답변 생성(`RetrieveAndGenerate`)을 수행한다. 검색 문서 인용이 없거나 생성 본문이 비어 있으면 기본 안내 문구를 사용한다. 응답에 답변과 출처 제목을 담는다. |
| 메뉴 위치 안내 | `ChatbotAnswerText`는 답변의 문단·목록·강조·코드를 렌더링한다. 경로가 답변에 포함돼도 텍스트로 표시된다. 서비스 가이드와 분야별 메뉴의 실제 이동은 React Router에 등록된 화면에서 제공한다. | 안내 문서에 메뉴 이름과 일부 경로를 기록한다. 예를 들어 주문 내역 질문에는 상단 메뉴의 주문 항목과 `/orders/products`를 설명할 수 있다. GUIDE API 계약에는 이동용 메뉴 ID나 링크 목록이 없다. |
| 상품 상세 이동 | 추천 모드에서 `GET /v1/commerce-catalogs/search/recommendations`를 호출한다. 프론트가 결과 유형과 ID로 상세 경로를 구성하고 허용된 패턴에 맞는 상품 카드를 React Router의 `Link`로 표시한다. | 카탈로그 추천 API가 의미 검색 후보를 구하고 현재 공개·판매 상태와 검색 조건을 대조해 상품 결과를 반환한다. 고객센터에서 상품 추천으로 판별한 질문은 문구 규칙으로 분기해 추천 모드를 선택하라는 안내 문장을 돌려준다. |

실제 주문 내역 조회는 `/orders/products` 화면에서 로그인 상태를 확인한 뒤 주문 API를 호출한다. 챗봇은 공개 이용 절차를 안내하며 개인 주문 내역을 대신 조회하지 않는다. 대화 이력은 브라우저 탭의 `sessionStorage`에 고객센터·추천 모드별로 최근 100개까지 보관하고, 질의에는 이전 대화를 함께 보내지 않는다. [챗봇 API](../chatbot/docs/chatbot-api-documentation.md) · [카탈로그 추천 설계](../commerce-catalog/docs/catalog-vector-search-design.md)

### 아쉬운 점과 개선 방향

- **답변에서 메뉴까지 한 번 더 찾아가야 한다.** 안내 문서에 경로가 있어도 클릭 동작은 생성되지 않는다. 현재 프론트 코드에서는 푸터의 `/support`와 `/guide` 링크에 대응하는 라우트도 확인되지 않는다. 푸터는 고객센터 위젯이나 실제 가이드 화면에 연결하고, 챗봇은 선택 가능한 메뉴를 별도로 제공하는 편이 좋다.
- **가이드와 라우터가 따로 관리된다.** 프론트의 FAQ·가이드, 백엔드 지식베이스 문서, React Router의 경로가 개별적으로 바뀌면 답변에 이전 메뉴 이름이나 경로가 남을 수 있다. 개선안으로 서버 응답에 `actions: [{ menuId: "ORDER_HISTORY" }]`를 추가하고, 프론트의 등록된 메뉴 목록에서 `menuId`를 경로와 버튼 문구로 해석할 수 있다. 로그인·역할 조건은 대상 화면과 API가 계속 확인한다. 응답에 포함할 메뉴 ID는 문서나 규칙과 매핑하고, 라우트 변경 시 매핑을 함께 검증한다.
- **응답 근거와 의도 분기에 제약이 있다.** 인용 유무만으로 각 안내 단계나 경로의 정확성을 검증할 수 없다. 문구 기반 추천 분기는 모호한 질문을 놓칠 수 있고, “거기는 어떻게 가요?”처럼 이전 질문을 전제로 한 질의는 맥락이 부족하다. 첫 방문 시 자주 찾는 메뉴를 고정 버튼으로 제공하면 이런 경우에도 이동할 수 있다.

프론트 확인 경로는 `prod-frontend/src/App.tsx`, `components/MainFooter.tsx`, `features/customer-support/` 아래의 `CustomerSupportWidget`, `ChatbotAnswerText`, `ChatbotAnswer`, `chatbotApi`, `recommendProducts`다. 백엔드에서는 고객센터 핸들러, 의도 분기 정책, KB 연동 서비스와 안내 원문을 확인했다. [고객센터 Lambda](../chatbot/adapters/lambda/src/main/java/com/memecommerce/chatbot/adapters/lambda/CreateChatbotMessageHandler.java) · [질문 분기 정책](../chatbot/domain/chatbot-domain/src/main/java/com/memecommerce/chatbot/domain/policy/ChatbotSupportIntentPolicy.java) · [KB 연동 서비스](../chatbot/infra/chatbot-infra/src/main/java/com/memecommerce/chatbot/infra/ChatbotKnowledgeServiceImplV1.java) · [안내 원문](../chatbot/knowledge/guides/shopping-guide.txt)

## 2. 밈모지 의뢰 승인과 거래 정책 검증

> 밈모지 의뢰는 백엔드에서 승인자 역할, 소유권, 현재 상태, 이미지별 심사 결과를 확인한 뒤 단계별로 처리합니다. 거래 정책은 검토·승인된 버전을 관리하고, 요청 시점에 적용할 규칙과 동의 기록을 백엔드에서 검증하는 구조를 권장합니다. 외부 법령 API는 조문과 시행일 변경을 확인하는 데 활용합니다.

### 현행 승인 로직

| 단계 | 백엔드 판정 |
| --- | --- |
| 초안 | 관리자와 일러스트레이터가 각각 승인한다. 한 역할만 승인하면 `DRAFT_ADMIN_APPROVED` 또는 `DRAFT_ILLUSTRATOR_APPROVED`에 머무른다. 두 역할의 승인이 모두 확인되면 `FINAL_PENDING`으로 전이한다. 정책은 승인 가능 상태, 반려 여부와 같은 역할의 중복 승인을 검사한다. |
| 요청자 최종안 심사 | 소유자가 `FINAL_SUBMIT` 상태에서 최종안을 심사한다. 저장된 각 이미지에 결정이 있어야 하고, 승인 요청에 반려 결정이 있으면 요청을 거절한다. 조건을 충족하면 `FINAL_OWNER_APPROVED`로 전이한다. |
| 관리자 최종안 심사 | 관리자 역할과 요청자 승인 상태를 함께 확인한다. 이미지별 판단을 반영하며, 반려 이미지가 있으면 `FINAL_REJECTED`로 처리한다. 승인 조건을 모두 충족하면 트랜잭션에서 `PAYMENT_PENDING` 상태와 카탈로그 Outbox를 기록한다. |

이 로직에서 확인한 것은 승인 권한과 상태 전이, 이미지별 심사 규칙이다. 이 승인 경로에서 적용 법령 버전, 거래별 별도 고지·동의 또는 외부 법률 판정과 연계하는 구현은 확인되지 않았다. 요청자의 최종안 승인은 결과물 심사 기록으로 다루고, 거래상 고지·동의가 필요한 경우에는 대상 문구와 동의 증적을 별도로 관리하는 편이 적절하다. [승인 서비스](../meme-emoji/app/meme-emoji-app/src/main/java/com/memecommerce/memeemoji/app/ApproveMemeEmojiApplicationServiceImplV1.java) · [승인 정책](../meme-emoji/app/meme-emoji-app/src/main/java/com/memecommerce/memeemoji/app/policy/approve/) · [밈모지 API 명세](backend-api-spec.md#meme-emoji)

### 설계 판단

| 방식 | 적합한 역할 | 비용과 한계 |
| --- | --- | --- |
| 백엔드 코드 | 역할·소유권, 승인 순서, 이미지 심사 완료, 적용 규칙과 고지·동의의 일치처럼 입력값으로 판정할 수 있는 조건 | 테스트와 재현이 쉽고 외부 호출 없이 일관되게 처리할 수 있다. 변경되는 고지 문구·시행일·적용 범위까지 코드에 직접 넣으면 정책 수정에도 애플리케이션 배포가 필요하다. |
| 버전 관리하는 정책 데이터 | 거래 유형·적용 조건, 고지 원문, 시행 기간, 공식 근거와 검토 이력 | 앱 배포와 별도로 정책을 갱신할 수 있다. 거래일에 적용된 버전을 보존하고, 운영자가 검토·승인한 버전만 활성화하는 절차가 필요하다. |
| 외부 법령 API 및 전문 검토 | 법령 원문·시행일·개정 이력 확인, 법적 성격이나 예외 적용이 불명확한 건 검토 | 공식 API는 법령 정보를 제공한다. 거래 사실관계를 해석하는 책임은 서비스에 남는다. 승인 요청마다 실시간 호출하면 지연·장애의 영향이 커지고, 판단 근거의 버전을 고정하지 않으면 과거 결과를 재현하기 어렵다. [법제처 현행 법령 조문 조회](https://open.law.go.kr/LSO/openApi/guideResult.do?htmlName=lsNwJoListGuide) · [개정 이력 조회](https://open.law.go.kr/LSO/openApi/guideResult.do?htmlName=lsDayJoRvsListGuide) |

**권장 구조는 백엔드가 거래 시점에 정책을 집행하고, 외부 자료는 정책 갱신에 사용하는 방식이다.** 정책 버전에는 적용 대상·시행 기간·근거 조문·고지 원문과 검토 이력을 남긴다. 거래 기록에는 적용 정책 버전, 실제 표시한 고지 버전, 별도 동의 여부 및 시각, 판단에 사용한 사실과 결과를 남긴다. 외부 동기화에 실패해도 이미 검토된 유효 정책을 사용할 수 있다. 적용할 유효 정책이 없거나 예외 요건 판단이 필요한 거래는 제한을 자동으로 적용하지 않고 수동 검토로 보낸다. 정책을 수정할 때는 진행 중 거래와 과거 거래에 미치는 영향도 검토한다.

### 법적 근거를 코드로 옮길 때

- **주문제작과 청약철회.** 주문에 따라 개별 제작한다는 사실만으로 일괄 환불 불가 처리하기는 어렵다. 주문제작 예외에는 청약철회를 인정할 경우 사업자에게 회복하기 어려운 중대한 피해가 예상되는지, 해당 거래에 사전 별도 고지를 했는지, 소비자의 서면 또는 전자문서 동의를 받았는지 검토해야 한다. 피해 요건은 결제 단계의 체크박스만으로 충족 여부를 결정할 수 없다. [전자상거래법 제17조](https://www.law.go.kr/법령/전자상거래법/제17조) · [시행령 제21조](https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lspttninfSeq=63483)
- **디지털콘텐츠·계약과 다른 이행.** 디지털콘텐츠 제공 개시를 이유로 제한을 검토한다면 제공 시점, 가분성, 제한 사실 표시와 시험 사용 수단 등 적용 요건을 별도로 확인한다. 표시·광고 또는 계약과 다르게 공급된 경우에는 제17조 제3항을 검토한다. 밈모지 거래가 제작 용역과 디지털콘텐츠 공급 중 어디에 해당하는지, 공급·제작 개시 이벤트에 어떤 법적 의미를 부여할지는 계약과 화면 흐름을 기준으로 확정해야 한다. [전자상거래법 제17조](https://www.law.go.kr/법령/전자상거래법/제17조)
- **소비자분쟁해결기준.** 한국소비자원은 이 기준을 분쟁 해결을 위한 합의·권고 기준으로 설명한다. 해당 품목 기준은 분쟁 처리와 운영 지침에 참고하고, 서비스의 내부 승인 요건이나 법령상 거래 제한 요건과 구분해 근거를 기록한다. [한국소비자원 소비자분쟁해결기준](https://www.kca.go.kr/odr/cm/in/rsltnCrtral.do)
