# 개발 가이드라인

## 테스트 전략
- **유닛테스트 중심**: 모든 비즈니스 로직은 단위 테스트 작성
- **외부 의존성 격리**: 외부 API는 인터페이스로 추상화
- **TestDouble 우선**: Fake, Stub 등 TestDouble 구현체 사용
- **MockK**: 정말 필요한 경우(복잡한 외부 의존성)에만 제한적으로 사용

## HTTP 클라이언트
- **RestClient + HttpInterface**: 선언형 HTTP 인터페이스 사용
- `@HttpExchange` 기반의 인터페이스 정의

## 설정 관리
- **@ConfigurationProperties 사용**: `@Value` 지양
- **타입 안전한 설정**: data class로 프로퍼티 그룹화
- **민감정보**: 환경 변수로 주입

## 아키텍처
- **레이어 구조**: Controller → Application → Infrastructure
  - `controller`: API 엔드포인트
  - `application`: 조립의 도구 (orchestration)
  - `domain`: 비즈니스 로직과 규칙
  - `infrastructure`: 데이터 접근 및 외부 연동
    - `external`: 외부 API 호출 (Cohere, Pinecone)
- **의존성 방향**: 하위 레이어가 상위 레이어를 참조하지 않음
- **DIP (Dependency Inversion)**: Domain이 Infrastructure를 직접 의존하지 않도록 인터페이스로 추상화
- **도메인 모델**: Fat domain model - 도메인 객체가 데이터와 행위를 함께 보유
- **책임 분리**: Application은 흐름 제어, Domain은 비즈니스 로직

## 외부 API
- **Cohere AI**: 텍스트 임베딩 생성
- **Pinecone**: 벡터 데이터베이스 (저장 및 검색)

## 할루시네이션 방지 전략
- LLM을 답변 생성에 사용하지 않음 (검색된 답변만 반환)
- 유사도 임계값(threshold) 설정하여 낮은 유사도는 "답변 없음" 처리

## 에러 처리
- 외부 API 호출 실패 시 적절한 에러 메시지 반환
- 타임아웃 및 재시도 정책 설정

## 코드 스타일
- Kotlin idioms 준수
- 불변성(immutability) 우선
- 명확한 네이밍
- Named parameter 적극 활용: 함수 호출 시 파라미터 이름 명시
