# Movi Android

Java와 XML(Android Views)로 구성된 Movi 앱입니다. 앱 모듈은 `app`입니다.

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| 언어 및 UI | Java 11, XML 기반 Android Views |
| UI 라이브러리 | AndroidX AppCompat, ConstraintLayout, Material Components for Android |
| 최소 지원 OS | Android 8.1 (Oreo, API 27) 이상 |
| 컴파일 및 타깃 SDK | Android 17 (API 37) |
| 빌드 | Gradle 9.6.0, Android Gradle Plugin 9.5.3, Kotlin DSL, 데몬 JDK 25 |
| 테스트 | JUnit 4, AndroidX Test, Espresso |

## 개발 환경

1. Git과 Android Studio를 설치한 뒤, 프로젝트를 내려받을 폴더에서 아래 명령을 실행합니다.

   ```sh
   git clone https://github.com/movi-kr/movi-kr-android.git
   cd movi-kr-android
   ```

2. Android Studio에서 **Open**을 눌러 방금 클론한 `movi-kr-android` 폴더를 엽니다. `settings.gradle.kts`는 이 폴더 바로 아래에 있습니다.
3. SDK Manager에서 **Android SDK Platform 37**을 설치합니다. SDK 경로를 찾지 못하면 프로젝트 폴더의 `local.properties`에 `sdk.dir`을 각자의 Android SDK 설치 경로로 설정합니다. `local.properties`는 Git에서 제외됩니다.
4. Android Studio 상단 메뉴에서 **File > Sync Project with Gradle Files**를 선택합니다. 편집기 상단에 **Sync Now** 알림이 보이면 그 버튼을 눌러도 됩니다. 동기화가 끝나면 프로젝트 창에서 `app` 모듈을 확인합니다.

프로젝트는 **Gradle Wrapper 9.6.0**과 **Gradle 데몬 JDK 25**를 사용합니다. 데몬 JDK 버전은 `gradle/gradle-daemon-jvm.properties`에 지정되어 있습니다. 앱 소스의 Java 호환 수준은 11입니다.

## 빌드 및 실행

`gradlew`와 `settings.gradle.kts`가 있는 프로젝트 폴더에서 디버그 APK를 빌드합니다.

| 환경 | 명령 |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat :app:assembleDebug` |
| macOS / Linux | `./gradlew :app:assembleDebug` |

APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다.

### 에뮬레이터에서 실행

1. Android Studio의 **Tools > Device Manager**에서 가상 기기를 만듭니다. API 37 시스템 이미지를 권장합니다.
2. 상단 기기 목록에서 가상 기기를 선택하고 `app` 실행 구성으로 **Run**을 누릅니다.

### 실제 기기에서 실행 (USB)

1. Android 8.1(API 27) 이상 기기에서 **개발자 옵션 > USB 디버깅**을 켭니다.
2. 데이터 전송이 가능한 USB 케이블로 PC에 연결하고, 휴대폰에 **USB 디버깅을 허용하시겠습니까?** 메시지가 뜨면 허용합니다.
3. Android Studio 상단 기기 목록에서 휴대폰을 선택하고 `app` 실행 구성으로 **Run**을 누릅니다.

## 디렉터리 구조

```text
.
├── .github/                         # PR 템플릿
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/movi/
│       │   │   ├── MainActivity.java
│       │   │   └── ui/components/    # 하단 바 등 공통 UI
│       │   └── res/
│       │       ├── drawable/        # 아이콘과 배경
│       │       ├── layout/          # 화면과 컴포넌트 레이아웃
│       │       ├── values/          # 기본 색상, 스타일, 간격, 문자열
│       │       └── values-night/    # 다크 모드 리소스
│       ├── test/                    # 단위 테스트
│       └── androidTest/             # 기기에서 실행하는 테스트
└── gradle/                          # Gradle Wrapper와 버전 카탈로그
```

## UI 리소스

- 브랜드 색상은 라이트·다크 모드에 맞춰 적용됩니다.
- 글자 스타일, 간격, 하단 탭 버튼은 공통 리소스로 관리합니다.
- 피그마 아이콘은 벡터로 관리하며, 각 아이콘에 용도와 기본 크기를 기록했습니다.
