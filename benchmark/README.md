# 📊 RAG Benchmark System

RAG 기반 QnA 시스템의 성능을 객관적으로 측정하기 위한 자동화된 벤치마크 도구입니다.

## 🎯 목적

RAG 시스템의 검색 정확도, 재현율, 지연시간 등을 정량적으로 평가하여:

- **설정 변경의 영향을 측정** (임계값, Rerank 활성화 등)
- **회귀 테스트**: 코드 변경이 성능을 저하시키지 않는지 검증
- **난이도별 분석**: 쉬운 질문 vs 어려운 질문 성능 비교
- **False Positive/Negative 추적**: 잘못된 답변 패턴 발견

## 🏗️ 시스템 아키텍처

```
┌─────────────────────────────────────────────────────────────┐
│                 BenchmarkController                          │
│               POST /benchmark/run                            │
└───────────────────────────┬─────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                   BenchmarkService                           │
│                                                              │
│  1. Load YAML Dataset    ─────► golden_queries.yml          │
│  2. Run Each Test Case   ─────► QnAService.findAnswer()     │
│  3. Calculate Metrics    ─────► Accuracy, Precision, Recall │
│  4. Generate Report      ─────► Markdown 리포트 생성         │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                      Reports                                 │
│                                                              │
│  benchmark/reports/                                          │
│  ├── 2025-01-14_15-30-45.md   (타임스탬프별 보관)          │
│  └── latest.md                 (항상 최신 결과)            │
└─────────────────────────────────────────────────────────────┘
```

## 🔄 벤치마크 실행 플로우

```
API 호출
    │
    ▼
┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓
┃ Step 1: YAML 데이터셋 로드                                ┃
┃ [BenchmarkService.loadTestCases]                         ┃
┃                                                          ┃
┃   golden_queries.yml 파싱                                ┃
┃   → test_cases (Positive 케이스)                         ┃
┃   → negative_cases (Negative 케이스)                     ┃
┃                                                          ┃
┃   Total: 37 cases (33 positive + 4 negative)             ┃
┗━━━━━━━━━━━━━━━┳━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛
                │
                ▼
┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓
┃ Step 2: 각 테스트 케이스 실행                             ┃
┃ [BenchmarkService.runSingleTest]                         ┃
┃                                                          ┃
┃   For each test case:                                    ┃
┃     1. QnAService.findAnswer(query) 호출                 ┃
┃     2. 응답 시간 측정 (latency)                          ┃
┃     3. 결과 검증:                                        ┃
┃        - Found: 기대 질문과 일치? → ✅/❌               ┃
┃        - NotFound: 찾으면 안되는 케이스? → ✅/❌         ┃
┃                                                          ┃
┃   ⚠️ Rate Limiting: Rerank 사용 시 7초 간격 대기        ┃
┃      (Cohere Trial key: 10 calls/min 제한)              ┃
┗━━━━━━━━━━━━━━━┳━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛
                │
                ▼
┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓
┃ Step 3: 메트릭 계산                                       ┃
┃ [BenchmarkService.generateReport]                        ┃
┃                                                          ┃
┃   - Accuracy: correctCases / totalCases                  ┃
┃   - Precision: TP / (TP + FP)                            ┃
┃   - Recall: TP / (TP + FN)                               ┃
┃   - Difficulty Breakdown: Easy/Medium/Hard 정확도        ┃
┃   - Latency Stats: avg/min/max                           ┃
┗━━━━━━━━━━━━━━━┳━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛
                │
                ▼
┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓
┃ Step 4: Markdown 리포트 생성                              ┃
┃ [BenchmarkService.saveReport]                            ┃
┃                                                          ┃
┃   benchmark/reports/2025-01-14_15-30-45.md               ┃
┃   benchmark/reports/latest.md                            ┃
┃                                                          ┃
┃   포함 내용:                                             ┃
┃   - 전체 메트릭 요약                                     ┃
┃   - 난이도별 정확도                                      ┃
┃   - False Positives 목록                                 ┃
┃   - False Negatives 목록                                 ┃
┃   - 전체 테스트 결과 테이블                              ┃
┗━━━━━━━━━━━━━━━┳━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛
                │
                ▼
           API 응답
```

## 📁 디렉토리 구조

```
benchmark/
├── datasets/
│   └── golden_queries.yml    # Golden dataset (39 test cases)
├── reports/                  # 벤치마크 결과 리포트
│   ├── 2025-01-14_15-30-45.md
│   └── latest.md
└── README.md
```

## 🎯 평가 메트릭 상세

### 1. Accuracy (정확도)
```
Accuracy = (정답 케이스 수) / (전체 케이스 수)
```
- 전체 테스트 중 올바르게 답변한 비율
- 가장 직관적인 지표

### 2. Precision (정밀도)
```
Precision = TP / (TP + FP)

TP (True Positive): 찾아야 하는데 올바르게 찾음
FP (False Positive): 찾으면 안되는데 잘못 찾음
```
- "답변을 제공했을 때, 그게 정확한가?"
- Precision이 낮으면 → 불필요한 답변이 많음

### 3. Recall (재현율)
```
Recall = TP / (TP + FN)

FN (False Negative): 찾아야 하는데 못 찾음
```
- "찾아야 하는 것을 얼마나 찾았는가?"
- Recall이 낮으면 → 임계값이 너무 높거나 검색 성능 부족

### 4. MRR (Mean Reciprocal Rank)
```
MRR = (1/N) × Σ(1/rank_i)
```
- 정답이 검색 결과 몇 번째에 나타나는지 측정
- **현재 미구현** (rank 계산 필요)

### 5. 난이도별 정확도

- **EASY**: 질문이 QnA와 거의 동일 (예: "Perso.ai의 주요 기능은?")
- **MEDIUM**: 질문 표현이 약간 다름 (예: "주요 기능 알려줘")
- **HARD**: 간접적이거나 의미 추론 필요 (예: "얘 뭐하는 앱이야?")

## 📊 Golden Dataset 구성

### Dataset 철학: Data-Centric AI

> "If you can solve it with data, don't solve it with code"

벤치마크 데이터셋은 다음 원칙을 따릅니다:

1. **Positive Cases**: 실제 답변을 찾아야 하는 질문
2. **Negative Cases**: 답변을 찾으면 안되는 질문 (무관한 질문)
3. **난이도 분류**: 질문 난이도에 따른 성능 분석
4. **카테고리 분류**: 서비스 개요, 기능, 요금 등

### 데이터셋 형식

```yaml
version: "1.0"
total_cases: 39

test_cases:
  - expected_question: "Perso.ai의 주요 기능은 무엇인가요?"
    query: "주요 기능 알려줘"
    should_find: true
    difficulty: HARD
    category: "features"

negative_cases:
  - query: "밥먹고싶어"
    should_find: false
    category: "out_of_scope"
```

### Question Text Matching 방식

**ID 기반 매칭이 아닌 질문 텍스트 매칭 사용**:

```kotlin
// ❌ ID 매칭 (UUID 재생성 시 실패)
expectedQnaId: "550e8400-e29b-41d4-a716-446655440000"

// ✅ 질문 텍스트 매칭 (안정적)
expectedQuestion: "Perso.ai의 주요 기능은 무엇인가요?"
```

**이유**: QnA 데이터 재등록 시 UUID가 변경되므로, 실제 질문 문자열로 비교하는 것이 안정적

## 🚀 사용법

### 1. API 엔드포인트

```http
POST http://localhost:8080/benchmark/run
```

### 2. IntelliJ HTTP Client

`.http/Benchmark.http` 파일 사용:

```http
### 벤치마크 실행
POST http://localhost:8080/benchmark/run
```

### 3. 응답 예시

```json
{
  "success": true,
  "data": {
    "timestamp": "2025-01-14T15:30:45",
    "totalCases": 39,
    "correctCases": 33,
    "accuracy": "84.62%",
    "precision": "92.31%",
    "recall": "85.71%",
    "mrr": "0.0000",
    "easyAccuracy": "100.00%",
    "mediumAccuracy": "90.00%",
    "hardAccuracy": "75.00%",
    "avgLatency": "245ms",
    "falsePositiveCount": 2,
    "falseNegativeCount": 4,
    "reportPath": "benchmark/reports/latest.md"
  }
}
```

### 4. 상세 리포트 확인

```bash
cat benchmark/reports/latest.md
```

## ⚠️ Rate Limiting 처리

### 문제: Cohere Trial Key 제한

```
Cohere Trial API: 10 calls/minute
벤치마크 테스트: 37 cases × Rerank 호출
→ Rate Limit 초과 (HTTP 429 Error)
```

### 해결: 자동 속도 조절

```kotlin
// BenchmarkService.kt
if (index > 0 && qnaProperties.useRerank) {
    Thread.sleep(7000)  // 7초 대기
    logger.debug("⏱️ Rate limit delay (7s)")
}
```

**예상 소요 시간**:
- 37 cases × 7초 = 259초 (약 4분 20초)
- + 각 테스트 실행 시간 (embedding + rerank) 1-2초
- **총 약 5분** 소요

### 대안

1. **Rerank 비활성화**: `use-rerank: false` 설정 (1분 이내 완료)
2. **Production API Key**: Rate limit 상향
3. **배치 실행**: 테스트를 10개씩 나눠서 실행

## 📈 리포트 해석 가이드

### 좋은 성능 지표

```
✅ Accuracy: 85% 이상
✅ Precision: 90% 이상 (불필요한 답변 최소화)
✅ Recall: 80% 이상 (필요한 답변 대부분 제공)
✅ Easy Accuracy: 95% 이상
✅ Avg Latency: 300ms 이하
```

### 문제 패턴 진단

| 증상 | 원인 | 해결 방법 |
|-----|------|---------|
| Precision 낮음 | False Positive 많음 | 임계값 상향 조정 (0.75 → 0.80) |
| Recall 낮음 | False Negative 많음 | 임계값 하향 조정 또는 데이터 증강 |
| Hard Accuracy 낮음 | 의미 추론 실패 | Rerank 활성화 또는 데이터 변형 추가 |
| Latency 높음 | API 호출 지연 | 캐싱, Batch 처리 고려 |
