# 🤖 Chatbot Vector DB - RAG 기반 QnA 챗봇

Cohere Embedding과 Pinecone Vector Database를 활용한 검색 기반(RAG) QnA 챗봇 시스템입니다.

## 🌐 데모

**🔗 [배포 링크](http://ec2-15-164-102-39.ap-northeast-2.compute.amazonaws.com:8080)**

## 📌 주요 특징

- **할루시네이션 방지**: LLM 생성 없이 기존 QnA 데이터에서만 답변 검색
- **QnA 통합 임베딩**: 질문과 응답을 함께 벡터화하여 의미적 검색 품질 향상
- **2단계 검색**: Vector Search (Top-7) → Cohere Rerank (Top-3)
- **임계값 필터링**: 신뢰도 0.6 이상일 때만 답변 제공
- **벤치마크 기반 최적화**: 자동화된 성능 평가 시스템

## 🛠️ 기술 스택

| 계층            | 기술                              | 버전    | 역할              |
|---------------|---------------------------------|-------|-----------------|
| **Backend**   | Kotlin + Spring Boot            | 3.5.7 | API 서버          |
| **Frontend**  | Thymeleaf                       | -     | 웹 UI            |
| **Embedding** | Cohere embed-v4.0               | -     | 텍스트 → 1024차원 벡터 |
| **Reranking** | Cohere rerank-multilingual-v3.0 | -     | 한국어 검색 재정렬      |
| **Vector DB** | Pinecone                        | 6.0.0 | 벡터 저장 및 검색      |
| **Build**     | Gradle (Kotlin DSL)             | -     | 빌드 도구           |

### 기술 선정 이유

**Pinecone**:

- 클라우드 기반 관리형 서비스로 인프라 구축 불필요
- 높은 성능과 확장성

**Cohere**:

- 다른 AI API(OpenAI, Anthropic)는 여유 Credit 부족
- **한국어(Korea) 공식 지원**으로 한국어 QnA에 최적
- Embedding과 Reranking을 모두 제공

## 🏗️ 시스템 아키텍처

```
사용자 질문
    │
    ▼
┌─────────────────────┐
│  1. QnA 임베딩      │  ← Cohere embed-v4.0
│  (질문+응답 통합)   │     1024차원 벡터
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  2. 벡터 검색       │  ← Pinecone
│  (Top-K=7)          │     코사인 유사도
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  3. 리랭킹          │  ← Cohere Rerank
│  (Top-N=3)          │     의미적 관련성 재평가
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

## 🔄 검색 파이프라인

### 1단계: 임베딩 생성

```kotlin
val combinedText = "${qna.question}\n${qna.answer}"
val embedding = embeddingRepository.createEmbedding(combinedText)
```

- 질문과 응답을 함께 임베딩하여 의미적으로 풍부한 벡터 생성
- Answer에 포함된 핵심 키워드와 컨텍스트 활용

### 2단계: 벡터 검색 (Top-K=7)

```kotlin
val candidates = vectorRepository.search(embedding.vector, topK = 7)
```

- Pinecone에서 코사인 유사도 기반 상위 7개 후보 검색
- 넓게 후보를 수집하여 누락 방지

### 3단계: 리랭킹 (Top-N=3)

```kotlin
val documents = candidates.map { it.metadata["answer"] }
val rerankResults = embeddingRepository.rerank(question, documents, topN = 3)
```

- Cohere Rerank로 실제 질문-답변 간 관련성 재평가
- 벡터 유사도만으로는 구분하기 어려운 미묘한 의미 차이 판별

### 4단계: 임계값 필터링

```kotlin
val bestMatch = finalResults.first()
return if (bestMatch.score >= 0.6) {
    QnAResult.Found(QnA.from(bestMatch), bestMatch.score)
} else {
    QnAResult.NotFound(suggestions)
}
```

- 신뢰도가 0.6 이상일 때만 답변 제공
- 그 외에는 유사 질문 제안으로 False Positive 방지

## 📊 성능 지표

### 최종 벤치마크 결과

| 메트릭           | 값      | 설명          |
|---------------|--------|-------------|
| **Accuracy**  | 48.65% | 전체 정답률      |
| **Precision** | 92.86% | 답변 제공 시 정확도 |
| **Recall**    | 41.94% | 필요한 답변 제공률  |
| **평균 응답 시간**  | 352ms  | -           |

### 난이도별 정확도

| 난이도    | Accuracy | 예시                     |
|--------|----------|------------------------|
| Easy   | 88.89%   | "Perso.ai는 어떤 서비스인가요?" |
| Medium | 41.67%   | "주요 기능은 무엇인가요?"        |
| Hard   | 31.25%   | "뭐 하는 곳이에요?"           |

**테스트 데이터셋**: 37개 케이스 (33개 Positive + 4개 Negative)

## 📈 정확도 향상 전략

RAG 시스템의 정확도를 높이기 위해 다음과 같은 전략들을 적용하고 벤치마크를 통해 검증했습니다.

1.  **QnA 통합 임베딩**: 초기에는 질문 텍스트만 임베딩했으나, 답변(Answer)에 더 풍부한 정보와 컨텍스트가 담겨있다는 점을 발견했습니다. 질문과 답변을 함께 임베딩하여 벡터화함으로써 검색 품질을 획기적으로 향상시켰습니다. (Recall 3배 이상 향상)

2.  **리랭커(Reranker) 도입**: 벡터 검색만으로는 미묘한 의미 차이를 파악하기 어려워, Cohere의 다국어 리랭커를 도입했습니다. 1단계 벡터 검색(Top-K)으로 후보를 넓게 수집한 후, 2단계 리랭킹(Top-N)으로 실제 질문-답변 관련성을 정교하게 재평가하여 정확도를 크게 높였습니다. (Accuracy 27% → 48%로 79.6% 향상)

3.  **임계값 기반 필터링**: 시스템이 항상 답변을 제공하려 하는 문제(False Positive)를 해결하기 위해 임계값(Threshold)을 도입했습니다. 신뢰도 점수가 0.6 미만인 경우 "관련 답변을 찾지 못했습니다" 메시지와 함께 유사 질문을 제안하여, 잘못된 정보 제공을 방지하고 사용자 신뢰를 유지합니다.

4.  **벤치마크 시스템 구축**: 주관적인 판단이 아닌 객관적인 데이터 기반으로 시스템을 개선하기 위해 자동화된 벤치마크 시스템을 구축했습니다. 이를 통해 각 전략의 효과를 정량적으로 측정하고, 회귀(Regression)를 방지하며, 데이터 기반의 의사결정을 가능하게 했습니다.

자세한 개발 과정 및 각 전략의 시행착오와 결과는 [TECHNICAL_DOCUMENTATION.md](TECHNICAL_DOCUMENTATION.md)를 참고하세요.

## 🔍 벤치마크 시스템

### 실행 방법

```bash
POST http://localhost:8080/benchmark/run
```

### 평가 메트릭

- **Accuracy**: 전체 정답률
- **Precision**: 답변 제공 시 정확도
- **Recall**: 필요한 답변 제공률
- **MRR**: 검색 순위 품질
- **Latency**: 응답 시간

## 📚 참고 자료

- [개발 여정 및 의사결정 과정](TECHNICAL_DOCUMENTATION.md)
- [최종 벤치마크 리포트](benchmark/reports/최종벤치마크.md)
- [Cohere Embed API](https://docs.cohere.com/reference/embed)
- [Cohere Rerank API](https://docs.cohere.com/reference/rerank)
- [Pinecone Documentation](https://docs.pinecone.io/)