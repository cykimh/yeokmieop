# API — 역미없(yeokmieop) v1

> 모든 응답은 `application/json`. 인증 필요 엔드포인트는 `Authorization: Bearer <accessToken>`.
> 미인증 요청(토큰 없음 또는 만료)은 **401** 으로 응답한다.
> 상세 스펙은 `/swagger-ui.html` (springdoc-openapi 자동 생성)에서 확인.

## 공통

- Base URL: `https://api.yeokmieop.io` (로컬: `http://localhost:8081`)
- 에러 응답 포맷:
  ```json
  { "data": null, "error": { "code": "INVALID_CREDENTIALS", "message": "이메일 또는 비밀번호가 올바르지 않습니다." } }
  ```
- 시간은 ISO-8601 (UTC), 클라이언트가 KST 변환

## 인증

| Method | Path | 인증 필요 | 설명 |
| --- | --- | --- | --- |
| POST | `/api/auth/signup` | 불필요 | 이메일/비밀번호/닉네임 가입. 응답 201: 사용자 + 토큰 쌍 |
| POST | `/api/auth/login` | 불필요 | 로그인 |
| POST | `/api/auth/refresh` | 불필요 | refresh token으로 access token 재발급 (토큰 회전) |
| POST | `/api/auth/logout` | 불필요 | refresh token 서버측 폐기 (멱등 — 이미 폐기된 토큰도 200) |

### POST /api/auth/signup
**Request**
```json
{ "email": "u@example.com", "password": "********", "nickname": "역사고수" }
```
**Response 201**
```json
{
  "user": {
    "id": "...", "email": "...", "nickname": "...",
    "level": 1, "exp": 0,
    "rankCode": "COMMONER", "rankName": "백성", "nextRankAtLevel": 6
  },
  "tokens": { "accessToken": "...", "refreshToken": "..." }
}
```

`rankCode`는 enum 코드 (COMMONER/HYANGNI/HYEONGAM/GUNSU/GWANCHALSA/PANSEO/YEONGUIJEONG), `rankName`은 한글 표기. 최고 등급(영의정) 도달 시 `nextRankAtLevel`은 null.

### POST /api/auth/refresh

refresh token 회전(rotation): 호출마다 새 jti 발급 + 이전 jti 폐기. 폐기된/만료된/DB 미존재 jti 사용 시 401 `INVALID_REFRESH_TOKEN`.

**Request**
```json
{ "refreshToken": "..." }
```
**Response 200**
```json
{ "accessToken": "...", "refreshToken": "..." }
```

### POST /api/auth/logout

**Request**
```json
{ "refreshToken": "..." }
```
**Response 200** (본문 없음)

## 사용자/스탯

모든 엔드포인트 인증 필요.

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/users/me` | 내 프로필 (레벨, 경험치, 관직 포함) |
| GET | `/api/users/me/stats` | 스탯 (STR/INT/VIT, 레이더 차트 데이터) |
| GET | `/api/users/me/streak` | streak 정보 |
| GET | `/api/users/me/badges` | 내 획득 뱃지 목록 |
| GET | `/api/users/me/activity?days=30` | 최근 N일 일별 풀이 수 (KST). `[{date, count}, ...]`. days 최대 90 |

## 카테고리/문제

| Method | Path | 인증 필요 | 설명 |
| --- | --- | --- | --- |
| GET | `/api/categories` | 필요 | 시대 × 국가 카테고리 목록. `era`, `country` 포함 |
| GET | `/api/questions?categoryId=&difficulty=&size=10` | 필요 | 출제용 문항 N개 |

### GET /api/categories
**Response 200**
```json
[
  { "id": 1, "code": "KR_PREHISTORIC_GOJOSEON", "name": "선사·고조선",           "era": "PREHISTORIC_GOJOSEON", "country": "KR" },
  { "id": 2, "code": "KR_THREE_KINGDOMS",       "name": "삼국",                  "era": "THREE_KINGDOMS",       "country": "KR" },
  { "id": 3, "code": "KR_NORTH_SOUTH",          "name": "남북국(통일신라·발해)", "era": "NORTH_SOUTH",          "country": "KR" },
  { "id": 4, "code": "KR_GORYEO",               "name": "고려",                  "era": "GORYEO",               "country": "KR" },
  { "id": 5, "code": "KR_JOSEON_EARLY",         "name": "조선 전기",             "era": "JOSEON_EARLY",         "country": "KR" },
  { "id": 6, "code": "KR_JOSEON_LATE",          "name": "조선 후기",             "era": "JOSEON_LATE",          "country": "KR" },
  { "id": 7, "code": "KR_ENLIGHTENMENT",        "name": "개항기",                "era": "ENLIGHTENMENT",        "country": "KR" },
  { "id": 8, "code": "KR_JAPANESE_OCCUPATION",  "name": "일제강점기",            "era": "JAPANESE_OCCUPATION",  "country": "KR" },
  { "id": 9, "code": "KR_CONTEMPORARY",         "name": "현대",                  "era": "CONTEMPORARY",         "country": "KR" }
]
```

`era` 값 9종: `PREHISTORIC_GOJOSEON` / `THREE_KINGDOMS` / `NORTH_SOUTH` / `GORYEO` / `JOSEON_EARLY` / `JOSEON_LATE` / `ENLIGHTENMENT` / `JAPANESE_OCCUPATION` / `CONTEMPORARY`. `country`는 ISO 2자리(`KR` 등). `UNIQUE(era, country)` 제약.

## 퀴즈 세션

모든 엔드포인트 인증 필요.

| Method | Path | 설명 |
| --- | --- | --- |
| POST | `/api/quiz/sessions` | 세션 시작 (`questionCount`, `categoryId`) |
| POST | `/api/quiz/sessions/{id}/complete` | 풀이 결과 일괄 제출 |
| GET | `/api/quiz/sessions/{id}/attempts` | 세션의 풀이별 상세 (정/오답, 정답 인덱스) — 결과 페이지용 |

### POST /api/quiz/sessions/{id}/complete
**Request**
```json
{
  "attempts": [
    { "questionId": 12, "selectedIdx": 2, "timeSpentMs": 7321 },
    { "questionId": 13, "selectedIdx": 0, "timeSpentMs": 4012 }
  ]
}
```
**Response 200**
```json
{
  "session": { "correctCount": 8, "expGained": 105, "leveledUp": true, "newLevel": 2 },
  "statsDiff": { "str": 3, "intelligence": 1, "vit": 2 },
  "newBadges": [{ "code": "PERFECT_10", "name": "만점의 맛" }]
}
```

## 랭킹

인증 필요.

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/ranking?season=YYYY-MM&page=0` | 월별 시즌 랭킹 (해당 월 활동자, 누적 level/exp 기준). `season` 생략 시 현재 월 |

**Response 200** 예시
```json
{
  "season": "2026-05",
  "page": 0,
  "pageSize": 20,
  "entries": [
    { "rank": 1, "nickname": "역사고수", "level": 12, "exp": 3400, "isMe": false }
  ]
}
```

## 방명록

인증 필요.

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/guestbook?page=0&size=20` | 전체 공유 방명록 최신순 |
| POST | `/api/guestbook` | 방명록 작성 (body 최대 500자). 응답 201 |

**POST Request**
```json
{ "body": "오늘도 역사 공부 완료!" }
```
**GET Response 200**
```json
{
  "entries": [
    { "id": 1, "authorName": "역사고수", "body": "오늘도 역사 공부 완료!", "createdAt": "2026-05-18T15:00:00Z" }
  ],
  "page": 0,
  "pageSize": 20,
  "total": 42
}
```

## AI 해설 / 대시보드 코칭

인증 필요.

| Method | Path | 설명 |
| --- | --- | --- |
| POST | `/api/ai/explain` | `{ questionId, userAnswerIdx }`. 사용자별 rate limit (분/일). 캐싱된 해설 있으면 즉시, 없으면 Claude 호출 |
| GET | `/api/dashboard/coaching` | 오늘의 한 줄 코칭 (Claude, 관직 컨텍스트 포함) |

## 뱃지 카탈로그

인증 불필요 (실제 구현은 `anyRequest().authenticated()`에 포함되므로 인증 필요).

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/badges` | 전체 뱃지 카탈로그 (획득 여부 무관) |

## 기타

| Method | Path | 인증 필요 | 설명 |
| --- | --- | --- | --- |
| GET | `/api/ping` | 불필요 | 서버 상태 확인 |
| GET | `/actuator/health` | 불필요 | Spring Actuator 헬스 |

## 에러 코드 일람

| HTTP | code | 발생 상황 |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | `@Valid` 필드 검증 실패, 쿼리/경로 파라미터 타입 오류, 필수 파라미터 누락 |
| 400 | `MALFORMED_REQUEST` | 파싱 불가 JSON 본문 |
| 400 | `MISSING_CATEGORY` | categoryId 없이 questions 조회 |
| 400 | `UNKNOWN_QUESTION` | 세션에 없는 문항 제출 |
| 400 | `INVALID_SEASON` | 잘못된 시즌 형식 |
| 401 | `UNAUTHORIZED` | 토큰 없음 또는 만료 (Spring Security 엔트리포인트 포함) |
| 401 | `INVALID_CREDENTIALS` | 이메일/비밀번호 불일치 |
| 401 | `INVALID_REFRESH_TOKEN` | refresh token DB 미존재/폐기/만료 |
| 403 | `FORBIDDEN` | 다른 사용자 세션 접근 |
| 404 | `USER_NOT_FOUND` | 사용자 없음 |
| 404 | `STATS_NOT_FOUND` | 스탯 없음 |
| 404 | `STREAK_NOT_FOUND` | streak 없음 |
| 404 | `SESSION_NOT_FOUND` | 세션 없음 |
| 404 | `QUESTION_NOT_FOUND` | 문항 없음 |
| 409 | `DUPLICATE_EMAIL` | 이메일 중복 |
| 409 | `DUPLICATE_NICKNAME` | 닉네임 중복 |
| 409 | `ALREADY_COMPLETED` | 이미 완료된 세션 재제출 |
| 429 | `RATE_LIMIT_MINUTE` | AI 분당 한도 초과 |
| 429 | `RATE_LIMIT_DAY` | AI 일일 한도 초과 |
| 500 | `INTERNAL_ERROR` | 서버 내부 오류 |
