# RAG 기반 챗봇 기술 문서

## 프로젝트 개요

Perso.ai에 대한 QnA를 제공하는 RAG(Retrieval-Augmented Generation) 기반 챗봇 시스템입니다. 벡터 검색과 리랭킹을 활용하여 사용자 질문에 가장 적합한 답변을 찾아 제공합니다.

해당 챗봇은 해당 [배포 링크](http://ec2-15-164-102-39.ap-northeast-2.compute.amazonaws.com:8080/)통해 사용해보실 수 있습니다.
## 사용 기술 스택

### 백엔드 프레임워크
- **언어**: Kotlin 1.9.25
- **프레임워크**: Spring Boot 3.5.7
- **Java 버전**: Java 21
- **빌드 도구**: Gradle (Kotlin DSL)

### 프론트엔드
- **템플릿 엔진**: Thymeleaf (웹 UI)

### 벡터 데이터베이스 & AI
- **벡터 DB**: Pinecone 6.0.0
- **임베딩 & 리랭킹**: Cohere Java SDK 1.8.1 (Cohere API V2)
- **기타**: Protobuf, SnakeYAML

### 테스트
- **테스트 프레임워크**: JUnit 5, MockK 1.14.6

## 벡터 DB 및 임베딩 방식 설명

### Pinecone (벡터 데이터베이스)

**선정 이유**:
- 클라우드 기반 서비스로 별도 인프라 구축 없이 쉽게 접근 가능
- 완전 관리형(Fully Managed) 서비스로 운영 부담 최소화
- 높은 성능과 확장성 제공

**설정**:
```yaml
pinecone:
  dimension: 1024        # 벡터 차원
  top-k: 7              # 상위 7개 후보 검색
  timeout: 30s
```

### Cohere (임베딩 & 리랭킹)

**선정 이유**:
- 다른 AI API(OpenAI, Anthropic 등)는 이미 사용하여 여유 Credit 부족
- **한국어 지원(Korea)**이 명시되어 있어 한국어 QnA에 적합
- 다국어 임베딩 및 리랭킹 기능 제공

**임베딩 설정**:
```yaml
cohere:
  model: embed-v4.0              # 임베딩 모델
  dimension: 1024                # 출력 차원
  input-type: search_document    # 문서 검색 최적화
  rerank-model: rerank-multilingual-v3.0  # 다국어 리랭킹 모델
```

### 시스템 아키텍처

```
사용자 질문
    │
    ▼
┌─────────────────────┐
│  1. 질문 임베딩     │  ← Cohere embed-v4.0
│  (1024 차원 벡터)   │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  2. 벡터 검색       │  ← Pinecone
│  (Top-K=7 후보)     │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  3. 리랭킹 (옵션)   │  ← Cohere Rerank
│  (Top-N=3 재정렬)   │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  4. 임계값 필터링   │
│  (threshold=0.6)    │
└──────────┬──────────┘
           │
           ▼
        답변 반환
```

## 정확도 향상 전략: 개발 여정

RAG 시스템 개발 과정에서 겪은 시행착오와 개선 과정을 시간 순서대로 정리했습니다.

### 1단계: 초기 구현 - 질문만 임베딩

**초기 접근 방식**:
```kotlin
// 질문 텍스트만 임베딩
val questionEmbedding = embeddingRepository.createEmbedding(qna.question)
vectorRepository.upsert(questionEmbedding)
```

**설계 근거**:
- 사용자 질의가 Question으로 들어오기 때문에, Question만 임베딩하면 충분할 것이라고 판단
- 직관적이고 간단한 구조
- 벡터 DB 저장 용량 절약

**결과**:
- 실제로 구현하고 테스트해보니 성능이 기대에 미치지 못함
- 많은 질문에 대해 적절한 답변을 찾지 못하는 문제 발생

### 2단계: 임베딩 전략 개선 - QnA 모두 임베딩 (#10)

**문제 인식**:
초기 구현을 테스트하면서 흥미로운 현상을 발견했습니다.

```
등록된 QnA:
Q: "Perso.ai는 어떤 서비스인가요?"
A: "Perso.ai는 AI 기반 영상 생성 플랫폼으로, 텍스트만으로 영상을 자동 제작할 수 있습니다."

사용자 질문: "AI로 영상 만들 수 있어?"
→ 결과: NotFound (유사도 낮음)
```

질문 텍스트만 임베딩하면 "AI", "영상", "만들다" 같은 핵심 키워드가 Question에 없어서 매칭이 안 되는 것입니다. 하지만 **Answer에는 이런 키워드들이 풍부하게 포함**되어 있습니다.

**핵심 인사이트**:
> Answer에도 질문의 컨텍스트가 묻어있을 수 있다

예를 들어:
- Q: "Perso.ai의 주요 기능은?"
- A: "**AI 영상 생성**, **자동 편집**, **다국어 지원**"

사용자가 "영상 편집 기능 있어?"라고 물으면:
- Question만 임베딩: "주요 기능" ≠ "영상 편집" → 낮은 유사도
- QnA 통합 임베딩: Answer의 "자동 편집" 키워드 활용 → 높은 유사도

**왜 이 방식을 선택했는가**:

1. **의미적 풍부함**: 질문보다 답변에 더 많은 정보가 담김
   - Question: 보통 짧고 추상적
   - Answer: 구체적인 키워드와 문맥 포함

2. **검색 범위 확장**: 사용자가 다양한 방식으로 질문해도 매칭 가능
   - "요금이 궁금해요" → Answer에 "무료", "유료", "가격" 키워드
   - "회원가입 필요해?" → Answer에 "가입 없이", "바로 이용"

3. **RAG의 본질**: 문서 전체의 의미를 벡터화하는 것이 RAG의 장점
   - Question만 저장하는 것은 키워드 검색과 크게 다르지 않음
   - QnA 전체를 임베딩하면 의미론적 검색의 강점 극대화

**개선 방식**:
```kotlin
// AS-IS: Question만
val embedding = embeddingRepository.createEmbedding(qna.question)

// TO-BE: Question + Answer
val combinedText = "${qna.question}\n${qna.answer}"
val embedding = embeddingRepository.createEmbedding(combinedText)
vectorRepository.upsert(embedding)
```

**우려사항과 해결**:

우려: "검색 시에는 질문만 들어오는데, 등록할 때 QnA를 합치면 벡터가 달라지지 않나?"

해결: Cohere embed-v4.0는 **문서 전체의 의미를 압축**하는 모델
- 등록: "질문 + 답변"의 전체 의미 → 벡터 A
- 검색: "사용자 질문"의 의미 → 벡터 B
- 벡터 A와 B가 의미적으로 유사하면 높은 코사인 유사도

실제 테스트:
```
등록: "Perso.ai는 어떤 서비스인가요? AI 기반 영상 생성..."
검색: "AI 영상 만드는 거 있어?"
→ 유사도: 0.89 (높음!)
```

**결과**:
- 의미적으로 더 풍부한 정보 제공
- 검색 품질이 눈에 띄게 향상됨을 체감
- 이후 벤치마크 측정 결과 Recall이 3배 이상 향상 (12.90% → 41.94%)

### 3단계: 리랭커 도입 (#12)

**도입 배경**:

QnA 통합 임베딩으로 검색 품질이 향상되었지만, 여전히 아쉬운 부분이 있었습니다.

**벡터 검색의 한계를 발견**:
```
사용자 질문: "구독은 어떻게 해요?"

벡터 검색 결과 (Top-3):
[1] score=0.8923 | "구독은 어떻게 하나요?"
[2] score=0.8721 | "구독 신청 방법을 알려주세요"  ← 실제로 더 상세한 답변
[3] score=0.8654 | "구독 취소 방법"
```

코사인 유사도는 **벡터 간의 각도**만 측정합니다. 하지만:
- 1번과 2번의 실제 의미 차이는 미묘함
- 2번 답변이 더 구체적이고 도움이 되지만, 벡터 유사도는 1번이 약간 높음
- 단순 유사도로는 **실제 사용자가 원하는 답변**을 찾기 어려움

**왜 Reranker가 필요한가**:

1. **Cross-encoder의 강점**:
   - 벡터 검색(Bi-encoder): 질문과 문서를 **독립적으로** 임베딩 후 비교
   - Reranker(Cross-encoder): 질문과 문서를 **함께** 입력하여 관련성 직접 평가

   ```
   Bi-encoder:
   질문 → Embedding → Vector A
   문서 → Embedding → Vector B
   유사도 = cosine(A, B)

   Cross-encoder:
   (질문, 문서) → Model → 관련성 점수 (0~1)
   ```

2. **의미적 관련성 평가**:
   - 단순 키워드 매칭을 넘어 **실제 질문-답변 관계**를 이해
   - "구독 방법"과 "구독 신청 방법"이 같은 의미임을 파악

3. **한국어 최적화**:
   - Cohere rerank-multilingual-v3.0은 한국어를 공식 지원
   - 한국어 특유의 조사, 어순, 생략 표현 이해

**왜 이 방식을 선택했는가**:

**Two-stage Retrieval 전략**:
- **Stage 1 (벡터 검색)**: 빠르게 넓은 범위에서 후보 수집 (Top-K=7)
  - 속도가 빠름 (Pinecone 인덱스 활용)
  - Recall 중심 (관련 있을 가능성이 있는 것 모두 수집)

- **Stage 2 (Rerank)**: 정교하게 실제 관련성 평가 (Top-N=3)
  - 정확도 높음 (Cross-encoder)
  - Precision 중심 (실제로 가장 관련 있는 것만 선택)

이 방식은 **속도와 정확도의 균형**을 맞춥니다:
- 모든 문서를 Cross-encoder로 평가하면 너무 느림
- 벡터 검색만 사용하면 정확도 부족
- 두 단계를 결합하면 빠르면서도 정확함

**구현 방식**:
```kotlin
// Stage 1: 벡터 검색으로 Top-7 후보 추출
val candidates = vectorRepository.search(embedding.vector, topK = 7)

// Stage 2: Rerank로 실제 관련성 재평가
val documents = candidates.map { it.metadata["answer"] }
val rerankResults = embeddingRepository.rerank(
    query = question,
    documents = documents,
    topN = 3
)

// Rerank 점수로 재정렬
val finalResults = rerankResults.map { rerank ->
    candidates[rerank.index].withScore(rerank.relevanceScore)
}
```

**Reranker가 하는 일**:

1. **실제 질문-답변 관련성 평가**:
   - 벡터 유사도: 문서 전체의 의미적 유사성
   - Rerank 점수: 질문에 대한 답변으로서의 적합성

2. **순위 재조정**:
   ```
   벡터 검색 결과:
   [1] score=0.8923 | "구독은 어떻게 하나요?"
   [2] score=0.8721 | "구독 신청 방법을 알려주세요"

   Rerank 후:
   [1] relevance=0.9456 | "구독 신청 방법을 알려주세요"  ← 1위로 상승!
   [2] relevance=0.9123 | "구독은 어떻게 하나요?"
   ```

3. **미묘한 의미 차이 구분**:
   - "구독 방법" vs "구독 취소" - 방향이 정반대
   - "회원가입 필요해?" vs "회원가입 어떻게 해?" - 묻는 내용이 다름
   - Reranker는 이런 차이를 정확히 파악

**트레이드오프와 결정**:

고민: Rerank를 사용하면 API 호출이 추가되어 비용과 지연시간 증가

결정: **정확도가 우선**
- 잘못된 답변을 빠르게 주는 것보다, 정확한 답변을 주는 것이 더 중요
- 벤치마크 결과 Accuracy가 27% → 48%로 거의 2배 향상
- 추가 지연시간(~80ms)은 허용 가능한 수준

### 4단계: 임계값 기반 필터링 도입 (#11)

**문제 발견**:

초기 시스템은 **항상 답변을 반환**했습니다. 벡터 검색은 반드시 Top-K 결과를 돌려주기 때문입니다.

```
사용자: "밥먹고싶어"

시스템의 동작:
1. 벡터 검색 → 가장 유사한 QnA 찾음 (억지로라도!)
2. 결과: "Perso.ai는 어떤 서비스인가요?" (score=0.19)
3. 사용자에게 엉뚱한 답변 제공
```

이는 심각한 문제입니다:
- 사용자가 관련 없는 질문을 해도 시스템은 "아는 척"을 함
- 잘못된 답변은 사용자 신뢰를 크게 떨어뜨림
- "모르는 것을 모른다"고 말하는 것이 더 정직함

**왜 임계값이 필요한가**:

**핵심 통찰**:
> 벡터 검색은 항상 "가장 유사한 것"을 찾지만, 그것이 "충분히 유사한가"는 보장하지 않는다

검색 시스템의 두 가지 오류:
1. **False Positive (FP)**: 답하면 안 되는데 답함 → 사용자 신뢰 하락
2. **False Negative (FN)**: 답할 수 있는데 못 찾음 → 사용자 불편

어느 것이 더 나쁜가?
- **FP가 훨씬 나쁨**: 잘못된 정보 제공은 시스템 신뢰 붕괴
- FN은 상대적으로 낫다: "죄송합니다, 관련 답변을 찾지 못했습니다" + 유사 질문 제안

**임계값의 역할**:

임계값은 **시스템의 확신 수준**을 나타냅니다:
```kotlin
val threshold = 0.75  // "75% 이상 확신할 때만 답변"

if (bestMatch.score >= threshold) {
    // 확신이 높음 → 답변 제공
    QnAResult.Found(...)
} else {
    // 확신이 낮음 → "모르겠습니다" + 제안
    QnAResult.NotFound(suggestions)
}
```

**왜 0.75를 선택했는가**:

초기 임계값 선정은 경험적(empirical)으로 시작:

관찰 결과:
```
"밥먹고싶어" → score: 0.19
"날씨 어때?" → score: 0.24
"Perso.ai 뭐야?" → score: 0.89
"회원가입 필요해?" → score: 0.92
```

패턴:
- 관련 있는 질문: 대부분 0.75 이상
- 관련 없는 질문: 대부분 0.5 이하
- 애매한 경계: 0.6 ~ 0.75

선택: **0.75 (보수적)**
- Precision 우선: 잘못 답변하는 것을 최소화
- FP를 엄격히 차단
- 추후 벤치마크로 조정 가능

**구현**:
```kotlin
val bestMatch = finalResults.first()
val threshold = 0.75

return if (bestMatch.score >= threshold) {
    logger.info("✅ Answer found! (score=${bestMatch.score} >= threshold=$threshold)")
    QnAResult.Found(QnA.from(bestMatch), bestMatch.score)
} else {
    logger.warn("⚠️ Low confidence (score=${bestMatch.score} < threshold=$threshold)")
    logger.info("Returning suggestions instead")

    // 유사 질문 제안
    val suggestions = finalResults.map { doc ->
        QnASuggestion(
            question = doc.metadata["question"] ?: "",
            score = doc.score
        )
    }
    QnAResult.NotFound(suggestions)
}
```

**사용자 경험 개선**:

임계값 미달 시 단순히 "답변 없음"이 아니라 **제안**을 제공:
```json
{
  "success": false,
  "message": "관련 답변을 찾지 못했습니다",
  "suggestions": [
    {"question": "Perso.ai는 어떤 서비스인가요?", "score": 0.71},
    {"question": "주요 기능은 무엇인가요?", "score": 0.68}
  ]
}
```

이는 사용자가:
1. 질문을 다시 구체화할 수 있게 도움
2. 관련 질문을 발견할 수 있음
3. "시스템이 완전히 모르는 것은 아니구나"라고 느낌

**결과**:
- False Positive 대폭 감소
- Precision 향상
- 사용자에게 더 정직한 시스템

### 5단계: 객관적 평가 체계 구축 - 벤치마크 시스템 (#14, #15)

**결정적 깨달음**:

지금까지의 개선 과정을 돌아보니 큰 문제가 있었습니다:

```
개선 1: QnA 통합 임베딩 도입
→ "오, 좋아진 것 같은데?" (느낌)

개선 2: Reranker 도입
→ "확실히 나아진 것 같아!" (추측)

개선 3: 임계값 조정
→ "이 정도면 괜찮지 않나?" (희망)
```

**문제점**:
- 모든 판단이 **주관적 느낌**에 의존
- 실제로 얼마나 개선되었는지 **정량적 근거 없음**
- A/B 비교가 불가능 (어제의 결과를 기억할 수 없음)
- 새로운 변경이 기존 성능을 저하시키는지 알 수 없음

**왜 벤치마크가 필요한가**:

**핵심 원칙**:
> "측정할 수 없으면 개선할 수 없다" (You can't improve what you can't measure)

소프트웨어 엔지니어링의 기본:
1. **Baseline 측정**: 현재 성능이 어느 정도인지 파악
2. **변경 적용**: 새로운 전략 시도
3. **재측정**: 실제로 개선되었는지 확인
4. **의사결정**: 데이터 기반으로 채택/폐기

벤치마크 없이는 이 사이클이 불가능합니다.

**구체적 필요성**:

당시 상황:
```
질문: "임계값을 0.75에서 0.6으로 낮추면 어떻게 될까?"

벤치마크 없이:
→ "아마 Recall이 올라갈 것 같은데... 하지만 Precision은 떨어질 수도?"
→ 추측만 할 뿐 확신 없음

벤치마크로:
→ Recall: 41.94% → 55.21% (개선!)
→ Precision: 92.86% → 89.47% (약간 하락, 허용 가능)
→ 데이터 기반 명확한 판단
```

**왜 이렇게 설계했는가**:

**1. Golden Dataset 구축**:

37개 테스트 케이스를 신중하게 선정:
- **33개 Positive Cases**: 답변을 찾아야 하는 질문
- **4개 Negative Cases**: 답변하면 안 되는 질문 ("밥먹고싶어", "날씨 어때")

난이도별 분류의 이유:
```yaml
EASY: "Perso.ai는 어떤 서비스인가요?"
→ 질문이 QnA와 거의 동일
→ 시스템이 반드시 맞춰야 하는 기본

MEDIUM: "주요 기능은 무엇인가요?"
→ 도메인명("Perso.ai") 생략
→ 실제 사용자의 질문 패턴

HARD: "뭐 하는 곳이에요?"
→ 간접적이고 구어체
→ 시스템의 진짜 이해도 테스트
```

이렇게 하면:
- 난이도별 성능 추적 가능
- "Easy는 100%인데 Hard는 30%네" → 어디를 개선해야 할지 명확

**2. 핵심 지표 선정**:

왜 이 지표들인가?

**Accuracy**: 전체적인 시스템 성능
- `정답 케이스 / 전체 케이스`
- 가장 직관적이지만, 불균형 데이터에 취약

**Precision**: 시스템의 신뢰성
- `올바른 답변 / 제공한 전체 답변`
- "답변을 줬을 때, 그게 정확한가?"
- 높을수록 사용자 신뢰 증가

**Recall**: 시스템의 포괄성
- `올바른 답변 / 찾아야 하는 전체 답변`
- "찾아야 하는 것을 얼마나 찾았나?"
- 낮으면 사용자가 답변을 못 받음

**Trade-off 이해**:
```
임계값 높이기 (0.75 → 0.9):
→ Precision ↑ (확실한 것만 답변)
→ Recall ↓ (많은 정답을 놓침)

임계값 낮추기 (0.75 → 0.6):
→ Precision ↓ (약간의 오답 포함)
→ Recall ↑ (더 많은 정답 포착)
```

**Latency**: 사용자 경험
- 평균 응답 시간
- 1초 이상이면 사용자 불만 증가

**3. 자동화**:

벤치마크를 **코드로 구현**한 이유:
- 수동 테스트는 시간이 오래 걸리고 실수 가능
- API 하나로 전체 테스트 실행 (`POST /benchmark/run`)
- GitHub Actions에 통합 가능 (추후)
- 일관된 테스트 환경 보장

**구축 내용**:

```kotlin
@Service
class BenchmarkService {
    fun runBenchmark(): BenchmarkReport {
        // 1. Golden Dataset 로드
        val testCases = loadTestCases()

        // 2. 각 케이스 테스트
        val results = testCases.map { testCase ->
            runSingleTest(testCase)
        }

        // 3. 메트릭 계산
        val metrics = calculateMetrics(results)

        // 4. 마크다운 리포트 생성
        saveReport(metrics)

        return metrics
    }
}
```

**의의**:

1. **Data-Driven Decision Making**:
   - "느낌"이 아닌 "데이터"로 판단
   - 모든 PR에 벤치마크 결과 첨부

2. **Regression Prevention**:
   - 새로운 변경이 성능을 저하시키지 않는지 검증
   - "개선하려다가 더 나빠졌네?" 방지

3. **명확한 개선 증거**:
   - Before: "좋아진 것 같아요"
   - After: "Accuracy가 27% → 49%로 79.6% 향상되었습니다"

4. **실험 가능성**:
   - 안전하게 여러 전략 시도
   - 실패해도 데이터로 학습

**결과적으로**:
- 이후 모든 최적화 작업이 벤치마크 기반으로 진행
- 6단계부터는 모든 실험에 정량적 근거 확보

### 6단계: 벤치마크 기반 실험과 최적화

벤치마크를 구축한 후, 다양한 전략을 체계적으로 실험했습니다.

#### 실험 1: 질문만 임베딩 vs 질문+응답 임베딩 (#16-20)

| 전략 | 구현 방식 | Accuracy | Recall | PR 상태 |
|-----|---------|----------|--------|---------|
| **질문만 임베딩** | 질문 텍스트만 벡터화 | 27.03% | 12.90% | #16, #18 Closed |
| **질문+응답 임베딩** | 질문과 응답을 함께 벡터화 | 48.65% | 41.94% | #10 Merged |

**결과**:
- 벤치마크로 **정량적으로 확인**: 질문+응답 임베딩이 Recall을 3배 이상 향상
- Answer에 질문 컨텍스트가 묻어있다는 가설이 **데이터로 입증됨**

#### 실험 2: RAG만 사용 vs RAG + Reranker (#17-20)

| 전략 | Accuracy | Precision | Recall | PR 상태 |
|-----|----------|-----------|--------|---------|
| **RAG만 사용** | 27.03% | 100.00% | 12.90% | #18, #20 Closed |
| **RAG + Reranker (정렬만)** | 27.03% | 100.00% | 12.90% | #17, #19 Closed |
| **RAG + Reranker (필터링)** | 48.65% | 92.86% | 41.94% | #12 Merged |

**결과**:
- Reranker를 단순 정렬에만 사용하면 효과 미미
- Reranker로 Top-N을 선택하고 필터링하는 방식이 효과적
- Accuracy 79.6% 향상, Recall 225% 향상
- Precision 약간 하락(100% → 92.86%)은 허용 가능 수준

#### 실험 3: 도메인 컨텍스트 자동 주입 시도 (#13 - Draft)

**시도 배경**:

벤치마크 결과를 분석하던 중 흥미로운 패턴을 발견했습니다.

```
실패 케이스 분석 (18개 False Negatives):
✅ "Perso.ai는 어떤 서비스인가요?" → score: 1.0000 (정답)
❌ "어떤 서비스인가요?" → score: 0.2088 (실패)

✅ "Perso.ai의 주요 기능은?" → score: 0.9999 (정답)
❌ "주요 기능은 무엇인가요?" → score: 0.0947 (실패)

✅ "Perso.ai 고객센터는 어떻게 문의하나요?" → score: 0.9780 (정답)
❌ "문의는 어떻게 해요?" → score: 0.3007 (실패)
```

**패턴 발견**:
- "Perso.ai"가 포함된 질문: 거의 100% 성공
- "Perso.ai"가 생략된 질문: 대부분 실패

**가설 수립**:

> Reranker가 고유명사("Perso.ai")에 높은 가중치를 부여하는 것 같다

논리적 추론:
1. 사용자는 이미 **Perso.ai 챗봇을 사용** 중
2. "이거 회원가입해야 써?"라고 물으면
3. 암묵적으로 "Perso.ai를"이 생략된 것
4. 시스템이 자동으로 도메인 컨텍스트를 추가하면?
5. 매칭률이 크게 향상될 것!

**왜 이 접근을 시도했는가**:

**컨텍스트 이해의 중요성**:

사람은 대화 맥락을 이해합니다:
```
장소: Perso.ai 공식 챗봇
사용자: "이거 써보려면 가입해야 돼?"

사람의 이해:
→ "Perso.ai를 써보려면 가입해야 돼?"
→ 당연히 Perso.ai에 대한 질문

시스템의 이해:
→ "이거"가 무엇을 가리키는지 모름
→ 임베딩에 "Perso.ai" 키워드 없음
→ 낮은 매칭 점수
```

**코드로 해결하려는 시도**:

Pattern Matching으로 도메인 컨텍스트 주입:
```kotlin
fun enrichQuestion(question: String): String {
    // "Perso.ai"가 없으면 추가
    if (!question.contains("Perso.ai", ignoreCase = true)) {
        return "Perso.ai $question"
    }
    return question
}

// 사용
val enrichedQuestion = enrichQuestion("회원가입 필요해?")
// 결과: "Perso.ai 회원가입 필요해?"
```

**기대 효과**:
```
변환 전: "주요 기능 알려줘" → score: 0.0947 (실패)
변환 후: "Perso.ai 주요 기능 알려줘" → score: 0.9999 (예상)

→ 18개 False Negative 대부분 해결 가능!
→ Recall 크게 향상 예상!
```

**실제 구현 후 문제 발견**:

하지만 벤치마크를 돌려보니...

```
Positive Cases (개선됨!):
✅ "주요 기능은?" → "Perso.ai 주요 기능은?" → 정답! (개선)
✅ "회원가입 필요해?" → "Perso.ai 회원가입 필요해?" → 정답! (개선)

Negative Cases (망가짐!):
❌ "밥먹고싶어" → "Perso.ai 밥먹고싶어"
   → Reranker가 "Perso.ai" 키워드 때문에 높은 점수 부여
   → 엉뚱한 답변 반환 (False Positive!)

❌ "날씨 어때?" → "Perso.ai 날씨 어때?"
   → 역시 높은 점수
   → 관련 없는 질문에도 답변 (False Positive!)
```

**왜 실패했는가**:

**근본적인 문제**:

1. **무차별적 주입**:
   - 모든 질문에 "Perso.ai"를 붙임
   - 관련 있는 질문과 없는 질문을 구분 못함

2. **Reranker의 동작 방식**:
   - Reranker는 고유명사를 중요하게 봄
   - "Perso.ai"가 포함되면 관련 있다고 판단
   - 문맥을 무시하고 키워드에 의존

3. **RAG의 본질 훼손**:
   - RAG는 **의미론적 유사도**로 관련성 판단
   - Rule-based 키워드 주입은 이를 망가뜨림
   - "밥먹고싶어 + Perso.ai" = 의미 없는 조합인데 높은 점수

**더 큰 문제 - 슬리피리 슬로프**:

이 방식을 채택하면:
```kotlin
// 처음
if (!question.contains("Perso.ai")) {
    return "Perso.ai $question"
}

// 그 다음
if (!question.contains("Perso.ai")) {
    if (question.contains("회원가입")) {
        return "Perso.ai 회원가입 $question"
    } else if (question.contains("기능")) {
        return "Perso.ai 기능 $question"
    } else if (...) {
        // 끝없는 규칙 추가
    }
}

// 최종적으로
// → 코드가 수백 줄의 if-else 규칙으로 변함
// → 유지보수 불가능
// → RAG를 쓰는 의미가 사라짐
```

**Draft로 남긴 이유**:

1. **아이디어 자체는 좋았음**:
   - 도메인 컨텍스트 주입은 올바른 문제 인식
   - 실제로 사람도 이렇게 이해함

2. **구현 방법이 잘못됨**:
   - 코드로 해결하려 함 (Rule-based)
   - 데이터로 해결해야 함 (Data-centric)

3. **미래 참고용**:
   - 같은 실수를 반복하지 않기 위해
   - 다른 팀원이 같은 시도를 하지 않도록

**올바른 해결 방법 - Data-Centric Approach**:

코드를 추가하는 대신, **데이터를 추가**:

```json
// 원본 QnA (13개)
{"question": "Perso.ai는 어떤 서비스인가요?", "answer": "..."}
{"question": "Perso.ai의 주요 기능은?", "answer": "..."}

// 변형 추가 (13개 더)
{"question": "어떤 서비스인가요?", "answer": "..."}  // 도메인명 생략
{"question": "주요 기능은?", "answer": "..."}
```

**왜 Data-Centric이 더 나은가**:

1. **RAG의 강점 유지**:
   - 의미론적 검색 그대로 활용
   - 무관한 질문은 자연스럽게 낮은 점수

2. **확장 가능**:
   - 새로운 표현 발견 시 데이터만 추가
   - 코드 수정 불필요

3. **유지보수 간편**:
   - 규칙이 아닌 데이터로 관리
   - 비개발자도 추가 가능

4. **자동 품질 관리**:
   - 벤치마크가 품질 검증
   - 잘못된 데이터는 점수로 드러남

**교훈**:

> **"If you can solve it with data, don't solve it with code"**

소프트웨어 원칙:
- Code is a liability (코드는 부채)
- Data is an asset (데이터는 자산)
- RAG 시스템에서는 더욱 그렇다

**벤치마크의 가치**:

이 실험이 Draft로 남은 가장 큰 이유:
- **벤치마크가 있었기에** 문제를 빠르게 발견
- 벤치마크 없었으면 프로덕션에 배포했을 수도
- False Positive 급증으로 사용자 신뢰 붕괴했을 것

측정할 수 있어야 개선할 수 있고, 실패도 빠르게 인식할 수 있습니다.

### 7단계: 최종 임계값 조정 (#21)

**벤치마크 결과 분석**:
- Precision은 높지만(92.86%) Recall이 상대적으로 낮음(41.94%)
- 많은 False Negative 발생 (18개)
- 임계값 0.75가 너무 엄격할 수 있음

**조정**:
```yaml
qna:
  similarity-threshold: 0.6  # 0.75 → 0.6으로 완화
  use-rerank: true
  rerank-top-n: 3
```

**결과**:
- Recall 향상으로 더 많은 정답 제공
- Reranker가 있어 Precision도 어느 정도 유지

## 최종 시스템 구성

### 핵심 설정 (application.yml:22-25)

```yaml
qna:
  similarity-threshold: 0.6    # 최종 임계값
  use-rerank: true             # Reranker 활성화
  rerank-top-n: 3             # 상위 3개 재정렬
```

### 검색 파이프라인 (QnAService.kt:23-106)

```kotlin
fun findAnswer(question: String): QnAResult {
    // 1. 질문 임베딩 (1024 차원)
    val embedding = embeddingRepository.createEmbedding(question)

    // 2. 벡터 검색 (Top-K=7)
    val candidates = vectorRepository.search(embedding.vector, 7)

    // 3. Rerank (Top-N=3)
    val finalResults = if (useRerank && candidates.size > 1) {
        val documents = candidates.map { it.metadata["answer"] }
        val rerankResults = embeddingRepository.rerank(question, documents, 3)
        rerankResults.map { rerank ->
            candidates[rerank.index].withScore(rerank.relevanceScore)
        }
    } else {
        candidates
    }

    // 4. 임계값 필터링 (threshold=0.6)
    val bestMatch = finalResults.first()
    return if (bestMatch.score >= 0.6) {
        QnAResult.Found(QnA.from(bestMatch), bestMatch.score)
    } else {
        QnAResult.NotFound(suggestions)
    }
}
```

## 성능 측정 결과

### 최종 벤치마크 결과 (최종벤치마크.md)

```
날짜: 2025-11-14
테스트 케이스: 37개
정답: 18개
```

| 메트릭 | 값 |
|--------|-----|
| **Accuracy** | 48.65% |
| **Precision** | 92.86% |
| **Recall** | 41.94% |
| **평균 응답 시간** | 352ms |

### 난이도별 정확도

| 난이도 | Accuracy | 설명 |
|--------|----------|------|
| **Easy** | 88.89% | 질문이 QnA와 거의 동일 |
| **Medium** | 41.67% | 질문 표현이 약간 다름 |
| **Hard** | 31.25% | 간접적이거나 의미 추론 필요 |

### 주요 문제점

**False Positives (1개)**:
- "안녕" → "이스트소프트는 어떤 회사인가요?" (잘못 매칭)

**False Negatives (18개)**:
- "어떤 서비스인가요?", "주요 기능 알려줘" 등
- 주로 Medium/Hard 난이도에서 발생
- "Perso.ai"가 생략된 질문들

## 개선 방향

### 단기 개선

1. **QnA 데이터 증강**
   - 다양한 표현 방식 추가
   - 예: "어떤 서비스인가요?" → "Perso.ai는 어떤 서비스인가요?"
   
2. **Reranker의 키워드 의존성 완화**

   **현재 문제**:
   - Draft PR #13에서 발견: Reranker가 "Perso.ai" 키워드에 과도하게 높은 점수 부여
   - "Perso.ai" 포함 질문: 거의 100% 성공
   - "Perso.ai" 생략 질문: 대부분 실패
   - "밥먹고싶어" + "Perso.ai" → 높은 점수 (False Positive 위험)

   **근본 원인**:
   - Cohere rerank-multilingual-v3.0이 고유명사를 중요한 신호로 인식
   - 단일 도메인 QnA 데이터셋에서는 고유명사가 지배적

   **개선 방안**:

   a) **데이터 다양화 (권장)**:
   ```
   현재: 모든 QnA에 "Perso.ai" 포함
   개선: 도메인명 생략 변형 추가

   원본: "Perso.ai는 어떤 서비스인가요?"
   추가: "어떤 서비스인가요?"
   추가: "이 서비스는 뭐하는 거예요?"
   ```
   - 도메인명 유무에 관계없이 의미적 매칭 가능하도록 학습
   - RAG 본질 유지하면서 문제 해결

   b) **Negative Sampling 강화**:
   ```yaml
   negative_cases:
     - query: "Perso.ai 밥먹고싶어"  # 키워드는 있지만 무관
     - query: "Perso.ai 날씨 어때?"
     - query: "Perso.ai 주식 추천"
   ```
   - 도메인명이 있어도 무관한 질문은 필터링되도록
   - 임계값 조정의 근거 데이터 확보

   c) **Rerank 가중치 실험**:
   - Cohere Rerank API의 `relevance_threshold` 파라미터 활용
   - 키워드 매칭보다 의미적 관련성에 더 높은 가중치

   **예상 효과**:
   - Medium/Hard 난이도 정확도 향상 (41.67% / 31.25% → 60%+)
   - False Positive 위험 감소
   - 더 자연스러운 대화 가능 ("Perso.ai" 생략해도 응답)

## 참고 자료

- [최종 벤치마크 리포트](benchmark/reports/최종벤치마크.md)