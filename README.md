# Spring Boot MSA 학습 프로젝트

Spring Boot 기반의 E-Commerce + AI/LLM 통합 백엔드 학습 프로젝트입니다.
기본적인 쇼핑몰 도메인 위에 다양한 AI 기능(채팅, RAG, AI 에이전트, Function Calling)을 구현하였습니다.

---

## 기술 스택

| 분류 | 기술 |
|------|------|
| Language | Java 21 |
| Framework | Spring Boot 3.3.11 |
| Web Server | Undertow |
| Database | MySQL 8, PostgreSQL (Vector) |
| ORM | Spring Data JPA, Hibernate, QueryDSL |
| Migration | Flyway |
| AI | Spring AI 1.0.0, Google Gemini 2.5 Flash Lite |
| Embedding | Gemini Embedding 001 (3072 dims) |
| Vector DB | PGVector (HNSW index, Cosine distance) |
| Security | JWT (JJWT 0.11.5), BCrypt |
| API Docs | Springdoc OpenAPI (Swagger UI) |
| Etc | MapStruct, Lombok, Spring Cloud OpenFeign |

---

## 구현 기능 요약

```
1. E-Commerce 도메인       사용자 / 상품 / 주문 / 카테고리 CRUD
2. AI 채팅                 단순 채팅 / 컨텍스트 채팅 / 스트리밍 / 대화 히스토리 영속화
3. RAG 시스템              문서 업로드 → 청킹 → 벡터 임베딩 → 유사도 검색 → 답변 생성
4. AI 에이전트             ReAct / Plan-Execute / Self-Reflection / Adaptive Planning
5. Function Calling        날씨 / 계산기 / 현재시각 도구를 LLM이 자율 호출
6. 텍스트 처리             번역 / 요약 / 감성 분석 / 리뷰 분석 / 마케팅 문구 / 스토리 생성
```

---

## 도메인별 상세 기능

### 1. E-Commerce 도메인

#### 사용자 (User)
- 회원 가입 / 조회 / 수정 / 삭제
- 이메일 중복 검사
- BCrypt 비밀번호 암호화

#### 상품 (Product)
- 상품 등록 / 조회 / 수정 / 삭제
- **QueryDSL** 기반 페이지네이션 + 이름 검색 + 가격 범위 필터
- 카테고리 계층 구조 (부모-자식 self-join)
- 재고 차감 및 유효성 검사

#### 주문 (Order)
- 다수 상품 동시 주문
- 주문 시 재고 일괄 조회 → 재고 부족 시 예외 처리
- 총 결제 금액 자동 계산
- OrderProduct 중간 테이블로 주문 상세 관리

```
POST /api/users           # 회원 가입
GET  /api/products        # 상품 목록 (페이징, 검색)
POST /api/orders          # 주문 생성
```

---

### 2. AI 채팅 (Chat)

| 기능 | 설명 |
|------|------|
| 단순 채팅 | 1회성 메시지 응답 |
| 컨텍스트 채팅 | 쇼핑몰 어시스턴트 시스템 프롬프트 적용 |
| 인메모리 히스토리 | ConcurrentHashMap 기반 세션별 대화 기록 유지 |
| DB 영속 히스토리 | ChatConversation / ChatMessage 엔티티에 대화 저장 |
| 스트리밍 | Server-Sent Events(SSE)로 실시간 토큰 스트리밍 |
| 토큰 추적 | prompt / completion / total 토큰 수 DB 기록 |

```
POST /api/chat/gemini/simple        # 단순 채팅
POST /api/chat/gemini/history       # 인메모리 히스토리
POST /api/chat/gemini/real-history  # DB 영속 히스토리
POST /api/chat/gemini/stream        # SSE 스트리밍
```

---

### 3. 텍스트 AI 처리

```
POST /api/chat/sentiment      # 감성 분석
GET  /api/chat/translate      # 다국어 번역
GET  /api/chat/analyze        # 상품 리뷰 분석 (감성 + 점수 + 요약)
GET  /api/chat/summary        # 텍스트 요약
GET  /api/chat/marketing      # 마케팅 문구 생성
GET  /api/chat/story          # 창의적 스토리 생성
```

---

### 4. RAG (Retrieval-Augmented Generation)

문서를 벡터 DB에 저장하고, 질문에 유사한 문서 청크를 검색하여 AI가 답변을 생성하는 파이프라인입니다.

**처리 흐름**
```
파일 업로드 → TokenTextSplitter(500 tokens, 100 overlap) →
Gemini 임베딩(3072차원) → PGVector 저장 →
질문 입력 → 유사도 검색(HNSW + Cosine) → LLM 답변 생성
```

| 기능 | 설명 |
|------|------|
| 문서 업로드 | MultipartFile → 자동 청킹 → 벡터 임베딩 |
| 전체 문서 검색 | 모든 문서에서 유사 청크 검색 |
| 문서 한정 검색 | 특정 documentId 범위 내 검색 |
| 소스 반환 | 답변 근거가 된 원본 문서 청크 함께 반환 |
| 유사도 검색 | topK / threshold 설정 가능 |
| 검색 요약 | 검색 결과를 한 문장으로 요약 |

```
POST /api/vector/upload              # 문서 업로드
POST /api/rag/ask                    # RAG 질의응답
POST /api/rag/ask-with-source        # 소스 포함 답변
POST /api/rag/ask-in-document/{id}   # 특정 문서 내 검색
GET  /api/rag/search                 # 유사도 검색
GET  /api/rag/search-summary         # 검색 결과 요약
```

---

### 5. AI 에이전트

LLM이 도구를 자율적으로 사용하여 목표를 달성하는 4가지 에이전트 패턴을 구현했습니다.

#### ReAct Agent
Thought → Action → Observation 사이클을 반복하여 최종 답변 도출

#### Plan-and-Execute Agent
1단계: 목표 달성을 위한 계획 수립
2단계: 계획의 각 단계를 순서대로 실행
단계별 실행 결과를 다음 단계 컨텍스트로 누적

#### Self-Reflection Agent
초안 답변 생성 → 자체 검증 → 불충분하면 재생성 (최대 N회 반복)

#### Adaptive Planning Agent
실행 결과 검증 → 실패 시 자동으로 계획 재수립 (maxRePlanning 설정 가능)

```
POST /api/agent/solve             # ReAct 에이전트
POST /api/agent/solve/limited     # 도구 제한 에이전트
POST /api/agent/plan-execute      # Plan-and-Execute
POST /api/agent/reflect           # Self-Reflection
POST /api/agent/planning          # 기본 Planning
POST /api/agent/planning/detailed # 단계별 결과 추적
POST /api/agent/planning/adaptive # 적응형 재계획
```

---

### 6. Function Calling

LLM이 대화 중 필요에 따라 외부 도구를 자율 호출하는 기능입니다.

| 도구 | 입력 | 설명 |
|------|------|------|
| getWeather | city | 도시 날씨 조회 |
| calculator | a, b, operation | 사칙연산 수행 |
| getCurrentTime | - | 현재 시각 반환 |

```
POST /api/function/chat   # 도구 사용 가능 채팅
```

---

## 프로젝트 구조

```
src/main/java/com/arbeitslose/msa/lesson/
├── domain/
│   ├── user/              # 사용자 관리
│   ├── product/           # 상품 관리 (QueryDSL)
│   ├── order/             # 주문 처리
│   ├── category/          # 카테고리 계층 구조
│   ├── ai/                # 채팅 / 대화 영속화
│   ├── rag/               # RAG 질의응답
│   ├── vector/            # 벡터 문서 관리
│   ├── agent/             # AI 에이전트 패턴
│   └── function/          # Function Calling
└── global/
    ├── config/            # Chat, VectorStore, Security, QueryDSL 설정
    ├── exception/         # 공통 예외 처리
    └── response/          # 공통 응답 포맷

src/main/resources/
└── db/migration/
    ├── V1__init.sql
    ├── V2__create_table_user.sql
    ├── V3__create_product_table.sql
    ├── V4__create_ai_table.sql
    └── V5__create_vector_table.sql
```

---

## DB 스키마

```
users               # 사용자
products            # 상품 (category_id FK)
orders              # 주문 (user_id FK)
order_products      # 주문 상품 (order_id, product_id FK)
categories          # 카테고리 (parent_id self-join)
chat_conversations  # 대화 세션 (UUID PK)
chat_messages       # 대화 메시지 (token 추적)
vector_documents    # 업로드 문서 메타데이터
vector_store        # 벡터 임베딩 (3072차원, HNSW 인덱스)
```

---

## 실행 방법

### 사전 요구사항
- Java 21
- MySQL 8 (`spring_db` 데이터베이스 생성)
- PostgreSQL (`pgvector` extension 설치)
- Google AI Studio API Key

### 환경 설정
```yaml
# application.yaml
spring:
  ai:
    openai:
      api-key: {GOOGLE_AI_STUDIO_API_KEY}
```

### 빌드 및 실행
```bash
./gradlew build
./gradlew bootRun
```

### API 문서
서버 실행 후 `http://localhost:8080/swagger-ui/index.html` 접속
