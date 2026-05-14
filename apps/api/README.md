# yeokmieop-api

Spring Boot 4.0.1 / Java 25 / Gradle (Kotlin DSL).

## 부트스트랩 (최초 1회)

Gradle wrapper를 생성합니다. (시스템에 Gradle 8.10+ 설치 필요)

```bash
cd apps/api
gradle wrapper --gradle-version 8.10.2
```

생성 후 `./gradlew bootRun`으로 실행.

## 실행

```bash
./gradlew bootRun       # 개발 서버
./gradlew test          # 테스트
./gradlew check         # 정적 검사 + 테스트
./gradlew bootBuildImage # 컨테이너 이미지
```

## API 문서

기동 후 `http://localhost:8080/swagger-ui.html`.

## Health check

`GET /api/ping` → `{"status":"ok"}`.
