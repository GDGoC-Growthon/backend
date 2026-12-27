# 🏫 GROWTHON - 뽀모고 (Pomogo) Backend

> 뽀모도로 타이머와 고등학교 컨셉으로 공부 집중을 돕는 게이미피케이션 스터디 웹 서비스의 백엔드 API 서버입니다.

혼자 공부할 때 붙잡아 줄 무언가가 없는 사람들을 위한 서비스입니다.
등·하교를 하며, 교시 타이머로 공부하고, 쉬는 시간에 쉬고, 불시점검을 받고, 도전과제 달성 시 상장을 받습니다.
진짜 학교에 다니는 것처럼 하루 공부 흐름을 만들어 줍니다.
<br>
￼
 <img width="1408" height="788" alt="Pasted Graphic 1" src="https://github.com/user-attachments/assets/311bf7ea-e254-48d6-8e39-7c85cd8373b4" />

<img width="1412" height="788" alt="1교시 • 공부 중" src="https://github.com/user-attachments/assets/f237db4a-590c-45ba-a489-d974f7151edc" />

￼
- **개발 및 수정 기간**: `2026.12.01 ~ 2026.12.24`

<br>

## 🔗 링크

| 구분 | 주소 |
| :--- | :--- |
| 서비스 | https://ppomogo.vercel.app |
| 배포 서버 | https://pomogo.duckdns.org |
| API 명세서 (Swagger UI) | https://pomogo.duckdns.org/swagger-ui/index.html |
| 프론트엔드 레포 | https://github.com/GDGoC-Growthon/frontend |

<br>

## ✨ 주요 기능

### 1. 회원 및 개인 설정 (`User`)
- 아이디/비밀번호 회원가입, 로그인 및 Refresh Token 재발급
- JWT 인증 (Access Token + Refresh Token), 비밀번호는 BCrypt로 암호화해서 저장
- 칠판 목표 문구 및 D-Day 조회/수정
- 수업 중 불시점검 알림 허용 여부 설정

### 2. 등교, 시간표, 점심, 하교 (`DailyRecord`)
- 학습 루틴(`REGULAR` 50분 / `SHORT` 25분, 0.5교시) 시간표 설정
- 목표 교시를 채우면 점심시간 → 자율 선택으로 이어지는 하루 흐름
- 점심시간(식사 / 낮잠 / 자율학습) 완료 및 낮잠 미응답 시 강제 하교 처리
- 목표 교시 달성 여부에 따른 하교(`GO_HOME`) 또는 조퇴(`EARLY_LEAVE`) 정산
- 하교 후 다시 시간표를 설정하면 이어서 공부 가능 (경고 수, 불시점검 실패 횟수 초기화)

### 3. 수업 세션 (`StudySession`)
- 교시 시작 / 완주 / 그만하기 및 누적 학습 시간 기록
- 공부 모드 선택 (`PC` / `BOOK`)
- **화장실**: 50분 공부마다 1회 충전, 최대 5분. 5분을 넘기면 경고. 자리를 비운 동안 타이머는 일시정지
- **쉬는 시간**: 방금 끝낸 교시 기준으로 서버가 알려 줌 (`breakSeconds`, 50분 → 10분 / 25분 → 5분)
- **자율 선택**: 목표 교시와 점심을 마친 뒤 "한 교시 더"(50분) / "짧게 한 교시"(25분) / "하교하기"

### 4. 불시점검 (`Inspection`)
- 교시를 시작하면 서버가 불시점검(호명) 시각을 미리 예약 (정규 2회 / 단축 1회)
- 호명에 응답하지 못하거나 탭을 벗어나면 적발
- 적발 횟수에 따른 벌칙: 첫 적발은 경고(`WARNING`), 두 번째부터 깜지(`COPY_TEXT`)
- 하교 후 다시 등교하면 적발 횟수가 처음부터 다시 세어짐

### 5. 상장, 도전과제, 랭킹 (`UserAward`)
- 노력상, 성실상(10H/30H/50H), 모범상, 개근상, 향상상 조건 달성 시 자동 지급
- 매월 1일 자정(`@Scheduled`) 지난달 누적 공부 시간 1위에게 학업우수상 자동 지급
- 보유 상장 대표 타이틀 장착/해제 및 미달성 도전과제 상단 고정/해제
- 월간 누적 공부 시간 기준 이달의 공부왕 랭킹 조회

<br>

## 🛠 기술 스택 및 개발 환경

| 구분 | 기술 및 환경 |
| :--- | :--- |
| **Language & Framework** | Java 21, Spring Boot 4.2 |
| **Security & Auth** | Spring Security 7, JWT (jjwt 0.13, Access / Refresh Token), BCrypt |
| **Database & ORM** | MySQL, Spring Data JPA (Hibernate 7) |
| **API Docs & Validation** | Springdoc OpenAPI (Swagger), Jakarta Validation |
| **Build** | Gradle |
| **Infra & Deploy** | AWS EC2 (Ubuntu), Nginx (Reverse Proxy), Let's Encrypt (HTTPS), DuckDNS |
| **Collaboration** | GitHub, Notion, Postman |

<br>

## 🏗 아키텍처

```text
[사용자 브라우저]
       │
       ▼
[Vercel - 프론트엔드]  https://ppomogo.vercel.app
       │  /api/* 요청을 백엔드로 전달 (rewrites)
       ▼
[AWS EC2 (Ubuntu)]
  ├─ Nginx (80 / 443, HTTPS - Let's Encrypt)
  │     │  리버스 프록시
  │     ▼
  ├─ Spring Boot (8080)
  │     │
  │     ▼
  └─ MySQL
```
  
<br>

## 🗂 ERD

￼<img width="1092" height="854" alt="Pasted Graphic 3" src="https://github.com/user-attachments/assets/c75bec7c-1333-4fba-a2df-8483238c3534" />
<br>

| 테이블 | 설명 |
| :--- | :--- |
| `users` | 회원 정보, 누적 공부 시간, 칠판 목표, D-Day, 장착 타이틀, 고정한 도전과제 |
| `daily_records` | 하루 기록 (루틴, 목표/완료 교시, 경고 수, 불시점검 실패 횟수, 화장실 찬스, 점심, 출석 상태) |
| `study_sessions` | 교시 하나 (교시 번호, 루틴, 공부 모드, 공부/자리 비움 시간, 상태) |
| `inspection_log` | 불시점검 기록 (점검 종류, 결과, 벌칙) |
| `user_awards` | 받은 상장 |


users 1 ── N daily_records 1 ── N study_sessions 1 ── N inspection_log
users 1 ── N user_awards


<br>

## 📡 주요 API

> 전체 API와 요청/응답 예시는 [Swagger](https://pomogo.duckdns.org/swagger-ui/index.html)에서 확인할 수 있습니다.
> 회원가입, 로그인, 토큰 재발급을 뺀 모든 API는 `Authorization: Bearer {accessToken}` 헤더가 필요합니다.

| 구분 | Method | URL | 설명 |
| :--- | :--- | :--- | :--- |
| 인증 | POST | `/api/v1/auth/signup` | 회원가입 |
| | POST | `/api/v1/auth/login` | 로그인 |
| | POST | `/api/v1/auth/token` | 토큰 재발급 |
| 등교 | GET | `/api/v1/home` | 등교 및 오늘 기록 불러오기 |
| | POST | `/api/v1/timetable` | 시간표 설정 |
| | GET | `/api/v1/timetable/today` | 쉬는 시간에 오늘 시간표 조회 |
| 수업 | POST | `/api/v1/start` | 교시 시작 |
| | PATCH | `/api/v1/{sessionId}/mode` | 공부 모드 변경 |
| | POST | `/api/v1/{sessionId}/toilet/start` | 화장실 가기 |
| | POST | `/api/v1/{sessionId}/toilet/end` | 화장실 복귀 |
| | POST | `/api/v1/{sessionId}/complete` | 교시 완주 |
| | POST | `/api/v1/{sessionId}/stop` | 교시 그만하기 |
| 불시점검 | POST | `/api/v1/{inspectionId}/pass` | 불시점검 통과 |
| | POST | `/api/v1/{sessionId}/inspections/fail` | 불시점검 적발 |
| | POST | `/api/v1/{inspectionId}/penalty-complete` | 깜지 벌칙 완료 |
| 점심 | POST | `/api/v1/{dailyRecordId}/lunch/complete` | 점심시간 완료 |
| | POST | `/api/v1/{dailyRecordId}/lunch/sleep_timeout` | 낮잠 미응답 (강제 하교) |
| 하교 | POST | `/api/v1/{dailyRecordId}/go_home` | 하교 및 상장 정산 |
| 게시판 | GET | `/api/v1/award` | 도전과제 목록 조회 |
| 게시판 | GET | `/api/v1/ranking` | 이달의 공부왕 랭킹 조회 |
| 게시판 | PATCH | `/api/v1/award/equip` | 장착한 타이틀 수정 |
| 게시판 | DELETE | `/api/v1/award/equip` | 장착한 타이틀 해제 |
| 게시판 | PATCH | `/api/v1/award/pin` | 상단에 도전과제 고정 |
| 게시판 | DELETE | `/api/v1/award/pin` | 상단에 도전과제 해제 |

### 에러 응답 형식

json

{
  "errorCode": "SESSION_002",
  "message": "진행 중인 교시를 먼저 끝내 주세요."
}


| 코드 | 구분 |
| :--- | :--- |
| `COMMON_xxx` | 공통 (입력값 오류, 서버 오류 등) |
| `USER_xxx` | 회원 |
| `AUTH_xxx` | 인증 / 토큰 |
| `STUDY_xxx` | 일일 기록 / 본인 확인 |
| `SESSION_xxx` | 교시 |
| `AWARD_xxx` | 상장 / 랭킹 |

<br>

## 📁 프로젝트 구조

```text
src/main/java/com/growthon
├── domain
│   ├── award        # 상장, 도전과제, 이달의 공부왕 랭킹
│   ├── inspection   # 불시점검 및 벌칙(깜지)
│   ├── record       # 등하교, 시간표, 점심시간
│   ├── session      # 수업 세션, 화장실
│   └── user         # 회원가입, 로그인, 칠판, 알림 설정
└── global
    ├── config       # Security, Swagger 등 전역 설정
    ├── exception    # 공통 예외 처리 및 ErrorCode
    └── jwt          # JWT 토큰 발급 및 검증
```


각 도메인은 `controller` / `service` / `repository` / `entity` / `dto` / `enums`로 나뉘어 있습니다.

<br>

## 🚀 로컬 실행 방법

### 1. 준비
- JDK 21
- MySQL (데이터베이스를 하나 만들어 두기)

### 2. Repository clone

git clone https://github.com/GDGoC-Growthon/backend.git
<br>
cd backend


### 3. 환경변수 설정
IntelliJ: `Run → Edit Configurations → Environment variables`

| 이름 | 예시 | 설명 |
| :--- | :--- | :--- |
| `DB_URL` | `jdbc:mysql://localhost:3306/growthon_db?serverTimezone=Asia/Seoul` | MySQL 접속 주소 |
| `DB_USERNAME` | `root` | DB 사용자명 |
| `DB_PASSWORD` | (본인 MySQL 비밀번호) | DB 비밀번호 |
| `JWT_SECRET` | (터미널 또는 git bash에 'openssl rand -base64 48' 입력 후 발급 받은 키 입력) | JWT 서명용 시크릿 키 |
| `ACCESS_EXP` | `18000000` | Access Token 만료 시간 (ms, 5시간) |
| `REFRESH_EXP` | `604800000` | Refresh Token 만료 시간 (ms, 7일) |

> 비밀 값은 Git에 올리지 마세요.

### 4. 실행
- IntelliJ: `GrowthonApplication` 실행
- 터미널:
  ```bash
  ./gradlew bootRun
  ```
- 실행 후 http://localhost:8080/swagger-ui/index.html 에서 API를 확인할 수 있습니다.

<br>

## 👥 팀원 및 역할 분담

| 이름 | GitHub | 담당 역할 |
| :--- | :--- | :--- |
| **김수정** | [@sujeong24](https://github.com/sujeong24) | 상장/도전과제/랭킹(`UserAward`), 칠판/알림 설정(`User`), 등하교/시간표/점심(`DailyRecord`) |
| **이승호** | [@2tmdgh](https://github.com/2tmdgh) | 회원가입/JWT 인증(`User`), 수업 세션(`StudySession`), 불시점검(`Inspection`), AWS 배포 |

