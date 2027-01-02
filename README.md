# MOA

행사 신청, 입금 대조, 환불, 결산을 관리하는 총무용 서비스 (개발 중)

## 기술 스택

Java 21, Spring Boot 4.2, Spring Data JPA, Spring Security, Spring Session, MySQL 8.4, Redis 8, Flyway, Testcontainers

## 구조

```text
com.moa
├─ identity         회원가입, 로그인
├─ event            행사
├─ registration     참가 신청
├─ reconciliation   입금 대조
└─ settlement       반환, 지출, 결산

각 모듈: domain / application / adapter
```

## 실행

JDK 21과 Docker가 필요합니다. macOS와 Linux에서는 `./gradlew`를 사용합니다.

```powershell
java tools/LocalEnv.java
docker compose up -d --wait
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

상태 확인: `http://127.0.0.1:8080/actuator/health`

로그인은 세션 쿠키로 유지하며, 변경 요청에는 `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더로 함께 보냅니다.

| API | 설명 |
|---|---|
| `POST /api/v1/users` | 회원가입 (JSON) |
| `POST /api/v1/login` | 로그인 (폼 형식: `loginId`, `password`) |
| `POST /api/v1/logout` | 로그아웃 |
| `GET /api/v1/users/me` | 내 정보 |

로컬 계정은 `organizer1`, `organizer2`, `participant1`이며, 비밀번호는 생성된 `.env`의 `MOA_LOCAL_USER_PASSWORD`입니다.

## 테스트

```powershell
.\gradlew.bat test
.\gradlew.bat integrationTest
```

`integrationTest`는 Docker가 필요합니다. 저장소의 이름과 거래는 모두 가상 데이터입니다.
