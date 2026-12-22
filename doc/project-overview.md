# Triply — Project Overview

> 한국 여행 플래너 Android 앱. 친구/가족과 함께 여행 일정을 짜고 공유하는 것이 핵심.

## 1. 기본 정보

| 항목 | 값 |
|---|---|
| 패키지명 | `com.kteee.triply` |
| 최소 SDK | 26 (Android 8.0) |
| 타겟 SDK | 36 |
| compileSdk | 36 (minorApiLevel 1) |
| Java | 11 |
| Kotlin | 2.2.10 |
| AGP | 9.2.0 |
| Compose BOM | 2026.02.01 |

## 2. 기술 스택

### 아키텍처
- **Clean Architecture** (Domain / Data / Presentation 3계층)
- **Feature-based packaging**: `feature/auth`, `feature/trip` 단위로 도메인/데이터/UI 분리
- **MVVM** + 단방향 상태 흐름 (`StateFlow` UiState + `Channel` 단발성 이벤트)

### 핵심 라이브러리
- **DI**: Hilt 2.59.1 (KSP 컴파일러, KAPT 사용 안 함 — Kotlin 2.2 + AGP 9.x 호환성)
- **Navigation**: Navigation Compose 2.9.0 + `kotlinx-serialization`로 type-safe route
- **Firebase**: BoM 33.1.0 (Auth + Firestore + Storage)
- **이미지**: Coil 2.7.0 (`AsyncImage`)
- **로그인**: Credentials API + Google Identity (`googleid` 1.1.1) → CredentialManager
- **사진 선택**: `ActivityResultContracts.PickVisualMedia()` (Android Photo Picker, 권한 불필요)
- **DatePicker**: `android.app.DatePickerDialog` (네이티브) — Material3 DatePicker는 너무 느려서 사용 안 함

### KSP/KAPT 메모
- KAPT는 Kotlin 2.2 built-in 컴파일러와 호환 안 됨 → KSP `2.2.10-2.0.2` 사용
- `hilt-android-compiler`는 `ksp(...)`로 등록
- `gradle.properties`에 `android.disallowKotlinSourceSets=false` 필요

## 3. 패키지 구조

```
com.kteee.triply
├── TriplyApplication.kt              @HiltAndroidApp
├── MainActivity.kt                   @AndroidEntryPoint, enableEdgeToEdge(), AuthViewModel로 시작 화면/리다이렉트 결정
├── core/
│   ├── di/FirebaseModule.kt          Auth/Firestore/Storage 싱글턴 제공
│   ├── navigation/
│   │   ├── Screen.kt                 sealed interface (Login/Home/CreateTrip/TripDetail)
│   │   └── NavGraph.kt               NavHost (애니메이션 비활성화)
│   └── util/AppConstants.kt          GOOGLE_WEB_CLIENT_ID
├── feature/
│   ├── auth/
│   │   ├── domain/
│   │   │   ├── AuthRepository.kt
│   │   │   └── usecase/
│   │   │       ├── SignInWithGoogleUseCase.kt
│   │   │       └── ObserveAuthStateUseCase.kt
│   │   ├── data/AuthRepositoryImpl.kt    callbackFlow로 auth state 관찰
│   │   ├── di/AuthModule.kt              @Binds AuthRepository
│   │   └── presentation/
│   │       ├── AuthViewModel.kt          signInWithGoogle / signOut 노출
│   │       └── LoginScreen.kt
│   └── trip/
│       ├── domain/
│       │   ├── model/Trip.kt
│       │   ├── TripRepository.kt
│       │   └── usecase/
│       │       ├── CreateTripUseCase.kt
│       │       ├── GetTripsUseCase.kt
│       │       └── GetTripByIdUseCase.kt
│       ├── data/TripRepositoryImpl.kt
│       ├── di/TripModule.kt              @Binds TripRepository
│       └── presentation/
│           ├── home/                 HomeScreen, HomeViewModel, HomeUiState
│           ├── create/               CreateTripScreen, CreateTripViewModel, CreateTripUiState, CreateTripEvent
│           └── detail/               TripDetailScreen, TripDetailViewModel, TripDetailUiState, DetailTab
└── ui/theme/                         TriplyTheme
```

## 4. 도메인 모델

### Trip
```kotlin
data class Trip(
    val id: String,
    val name: String,
    val destination: String,
    val startDate: String,        // "yyyy.MM.dd"
    val endDate: String,
    val members: List<String>,    // 유저 UID 리스트
    val createdBy: String,        // 생성자 UID
    val coverImageUrl: String? = null,
)
```

## 5. Firebase 구조

### 프로젝트 설정
- **Authentication**: Google 로그인 활성화
- **Firestore Database**: 프로덕션 모드, 보안 규칙 적용 (아래 참조)
- **Storage**: us-east1 / us-west1 / us-central1 무료 리전 중 선택 (asia 리전은 Blaze 플랜 필요)
- **결제 플랜**: Spark (무료) — Storage용으로 Blaze 권장하지만 무료 리전 사용 시 Spark도 가능

### Firestore 컬렉션
```
trips/{tripId}
  ├─ name: String
  ├─ destination: String
  ├─ startDate: String
  ├─ endDate: String
  ├─ members: List<String>
  ├─ createdBy: String
  ├─ createdAt: Long (ms)
  └─ coverImageUrl: String  (빈 문자열이면 사진 없음)

users/{uid}
  ├─ avatarColor: String  ("#3CC8A1" 형태 hex, 가입 시 팔레트에서 랜덤 부여)
  └─ createdAt: Long (ms)
```
> 가입(첫 로그인) 시 `SignInWithGoogleUseCase`가 `EnsureUserUseCase`를 호출해서 users/{uid} 문서를 자동 생성. 이미 있으면 no-op. 회원탈퇴 후 재가입 시 새 UID라 새 색상이 부여됨.

### Storage 구조
```
trips/{userId}/{UUID}.jpg     커버 사진 (1080px 리사이즈, JPEG 80%)
```

### Firestore 보안 규칙
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /trips/{tripId} {
      allow read: if request.auth != null
        && request.auth.uid in resource.data.members;
      allow create: if request.auth != null
        && request.auth.uid == request.resource.data.createdBy
        && request.auth.uid in request.resource.data.members;
      allow update, delete: if request.auth != null
        && request.auth.uid in resource.data.members;
    }

    match /users/{userId} {
      allow read: if request.auth != null;
      allow create, update: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

### Storage 보안 규칙
```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /{allPaths=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```
> 개발 단계에선 위 규칙으로 시작. 운영 시엔 `match /trips/{userId}/{fileName}` 좁히기.

### 로컬 캐시 주의
Firestore Android SDK는 **기본적으로 오프라인 영속성 활성화** — 쓰기는 로컬 SQLite에 즉시 저장되고 서버 업로드는 큐에 대기. 콘솔에 데이터가 안 보여도 앱 화면에선 보일 수 있음. 디버깅 시 `폰 설정 → 앱 → Triply → 데이터 지우기`로 캐시 클리어.

## 6. 화면별 설계

### LoginScreen
- Triply 로고 + "함께 떠나는 여행 플래너, **트리플리**" (트리플리 강조)
- Google 로그인 버튼 (민트 배경 + 흰 글자, RoundedCornerShape(12dp))
- CredentialManager + GetGoogleIdOption으로 idToken 받아서 Firebase Auth 인증

### HomeScreen
- **상단**: 커스텀 44dp 바 + 로고 31dp (TopAppBar 미사용), 우측에 32dp 사용자 이니셜 아바타
- **아바타 메뉴**: 아바타 클릭 시 `DropdownMenu`로 "프로필 수정" / "로그아웃" 노출. 로그아웃은 `AuthViewModel.signOut()` → Firebase Auth 상태 변경 → `MainActivity`가 `Login`으로 리다이렉트
- **언더라인 탭** (전체/여행예정/여행중/여행완료): 좌측 정렬, 선택 시 민트 텍스트 + 2dp 민트 언더라인, 하단 1dp 회색 구분선
- **여행 리스트** (`LazyColumn`):
  - 썸네일 102x90 (라운드 12dp, placeholder bg `#E8E8E8`)
  - 옆 정보 영역: 뱃지 / 여행 이름 (16sp Bold) / 목적지 (핀 아이콘) / 기간 (달력 아이콘)
  - 우측: 공유/더보기 아이콘 (위쪽 정렬, 동작은 TODO)
  - 항목 사이 1dp 구분선 (`#F0F0F0`), 위/아래 20dp 패딩
- **상태 뱃지**:
  - 여행중 → 민트 (`#3CC8A1` + bg `#E6F7F2`), 라벨 "여행중"
  - 여행예정 → 주황 (`#EC8B3D` + bg `#FFEFDF`), 라벨 "D-N" / "D-DAY"
  - 여행완료 → 회색 (`#888888` + bg `#EFEFEF`), 라벨 "여행완료"
- **FAB**: 우하단 단일 `+` 버튼 (CreateTrip 진입). BottomBar는 사용하지 않음.
- **샘플 fallback**: `getTrips()` 실패/빈 결과 시 샘플 3건(`sample_jeju`, `sample_france`, `sample_japan`)을 임시로 노출 — 디버깅 시 헷갈리지 않게 주의 (실제 에러 화면이 표시되지 않음)

### CreateTripScreen — **디자인 컨벤션 레퍼런스**
- 상단 `CenterAlignedTopAppBar` 가운데 정렬 제목
- 커버 사진 영역 (230dp, bg `#EFEFEF`, 클릭 시 PhotoPicker, 선택 후 우상단 X로 삭제)
- 입력 필드 3종:
  - 여행 이름 / 목적지: 커스텀 BasicTextField + Box 테두리 (포커스 시 1dp 민트, 비포커스 0.7dp `#E0E0E0`)
  - 여행 기간: Card 안에 출발일/도착일 두 행 (탭 시 네이티브 DatePickerDialog 즉시 적용)
- **포커스 시 라벨도 민트로** 색 변경
- 라벨은 카드 밖 별도 Text (Float label 아님)
- 여행 기간 우측에 "N박N+1일" / "당일치기" 자동 표시
- 저장 버튼은 `bottomBar`에 고정 (`navigationBarsPadding()` 적용, `imePadding()`은 적용 안 함 — 키보드가 가리는 게 의도된 한국 앱 패턴)
- DatePickerDialog 테마: `Triply_DatePickerDialog` (헤더 색 민트)
- DatePicker 확인/취소 버튼 숨김 (날짜 탭 → 즉시 적용)

### TripDetailScreen
- 상단바: 가운데 여행 이름 + 좌측 뒤로
- **5개 메인 탭** (`SecondaryTabRow`, 균등 분할):
  - 개요 / 일정 / 경비 / 준비물 / 첨부파일
- 탭별 컨텐츠:
  - **개요**: 여행 정보 (이름/목적지/날짜/참여자 수)
  - **일정**: 지도 placeholder (180dp) + 일차 뱃지 LazyRow (선택 시 민트 채움) + 일정 카드 리스트
  - **경비/준비물/첨부파일**: 이모지 + 안내 placeholder (3단계 이후 구현)
- FAB: 개요 탭 외에서 표시 (탭별 추가 액션)

## 7. 디자인 시스템

### 색상 토큰
| 용도 | 헥스 |
|---|---|
| **Primary mint** (CTA/포커스/강조) | `#3CC8A1` |
| 상태-여행예정 (주황) | `#EC8B3D` / bg `#FFEFDF` |
| 상태-여행완료 (회색) | `#888888` / bg `#EFEFEF` |
| 상태-여행중 (민트) | `#3CC8A1` / bg `#E6F7F2` |
| 기본 테두리 | `#E0E0E0` (1dp) |
| 입력 박스 비포커스 테두리 | `#E0E0E0` 0.7dp |
| 입력 박스 포커스 테두리 | `#3CC8A1` 1dp |
| 라벨 텍스트 | `#555555` |
| 본문 텍스트 | `#1A1A1A` |
| 보조 텍스트 | `#666666`~`#888888` |
| Placeholder | `#CCCCCC` |
| 이미지/플레이스홀더 bg | `#E8E8E8` ~ `#EFEFEF` |
| 비활성 버튼 | `#CCCCCC` |
| 구분선 | `#E5E5E5` (탭) / `#F0F0F0` (리스트) |

### 타이포그래피
| 용도 | 크기 | 두께 |
|---|---|---|
| TopAppBar 제목 | 17sp | SemiBold |
| 화면 메인 텍스트 (이름) | 16sp | Bold |
| 입력 텍스트 | 16sp | Normal |
| 버튼 | 16sp | SemiBold |
| 탭 라벨 | 13~14sp | Medium / SemiBold(선택) |
| 필드 라벨 | 13sp | Medium |
| 보조 정보 | 12sp | Normal |
| 뱃지 | 10sp | SemiBold |

### 컴포넌트 규칙
- **모서리 라운드**: 카드/박스 = 10~12dp, 입력 박스 = 10dp, 버튼 = 12~16dp, 칩/뱃지 = 5~20dp
- **간격**: 페이지 좌우 패딩 16dp, 폼 섹션 간격 18dp, 라벨↔인풋 4dp
- **화면 전환 애니메이션**: 비활성화 (`EnterTransition.None` / `ExitTransition.None`)
- **저장/제출 버튼**: `Scaffold.bottomBar`에 고정, `navigationBarsPadding()` 적용, `imePadding()` 미적용
- **네이티브 DatePickerDialog**: 즉시 적용(확인 버튼 없음), 헤더 민트 테마

## 8. 외부 설정

### `local.properties` / API 키
- Firebase: `app/google-services.json` (프로젝트 설정 → 다운로드)
- Google Maps: 추후 추가 예정 (`MAPS_API_KEY`)

### `themes.xml` 커스텀 스타일
```xml
<style name="Triply.DatePickerDialog" parent="android:Theme.Material.Light.Dialog">
    <item name="android:colorAccent">#39B499</item>
    <item name="android:colorPrimary">#39B499</item>
    <item name="android:windowBackground">@android:color/white</item>
</style>
```

### AndroidManifest.xml 핵심
- `android:name=".TriplyApplication"`
- `MainActivity` 단일 액티비티
- 권한: 인터넷 (Firebase), 사진 선택은 PhotoPicker 사용해서 권한 불필요

## 9. 진행 상태 및 로드맵

### ✅ 완료
- 인증 (Google 로그인 + 자동 로그인 + 로그아웃)
- 여행 생성 (제목/목적지/기간/커버사진)
- 커버 사진 업로드 (1080px 리사이즈 + JPEG 80% 압축)
- 홈 (상태별 분류, 언더라인 필터 탭, 카드 리스트, 아바타 드롭다운)
- 여행 상세 페이지 스켈레톤 (5개 메인 탭, 일정 탭의 일차 뱃지)
- 디자인 시스템 정착

### 🚧 진행 중 / 다음 단계
1. **프로필 수정 화면** (홈 아바타 메뉴에서 진입 — 현재 메뉴 항목만 있고 화면 미구현)
2. **Google Maps 연동** (일정 탭 상단 지도)
   - `maps-compose` 의존성 추가
   - Google Cloud Console에서 Maps API 키 발급
3. **일정(Itinerary) CRUD**
   - 서브컬렉션 `trips/{id}/schedules` 설계
   - 일정 항목: 제목, 장소(lat/lng), 시간, 경비, 메모
   - 일정 추가 시트
4. **경비 추적**
5. **준비물 체크리스트** (`trips/{id}/items` 서브컬렉션)
6. **첨부파일** (Storage)
7. **멤버 초대** (공유 링크 / 초대 코드)
8. **여행 수정/삭제** (홈 카드의 더보기 / 공유 버튼 동작 포함)
9. **알림** (D-day 등)

## 10. 주요 디버깅 포인트 메모

- **`PERMISSION_DENIED`**: Firestore 보안 규칙 미적용 또는 미인증 상태. Auth 콘솔에서 UID 확인.
- **사진 업로드 실패**: Storage 활성화/규칙/`google-services.json` 최신 여부 확인. `Object` 권한 에러는 Storage 규칙 문제.
- **데이터 지웠는데 화면에 보임**: Firestore 로컬 캐시. 앱 데이터 지우기로 클리어.
- **DatePicker 느림**: Material3 DatePicker → 네이티브 `DatePickerDialog`로 교체 완료.
- **저장 버튼 키보드에 가림**: 의도된 동작 (한국 앱 패턴, `imePadding` 미적용).
- **빌드 에러 — KAPT incompatible**: Hilt 2.59.1+ + KSP 2.2.10-2.0.2 사용 (KAPT 사용 안 함).
