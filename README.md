# Item Lock — Fabric 1.20.1

## 방법 A: GitHub에서 자동 빌드 (설치 불필요)
1. GitHub에 새 저장소를 만들고 이 폴더 내용을 전부 업로드(push)합니다. (.github 폴더 포함)
2. 저장소의 Actions 탭 → 최신 실행 → Artifacts의 `itemlock-1.20.1`을 받으면 jar가 들어 있습니다.
   (`-sources.jar`가 아닌 `itemlock-1.0.0.jar`를 mods 폴더에 넣으세요)

## 방법 B: 로컬 빌드 (JDK 17 + Gradle)
    gradle wrapper --gradle-version 8.5
    ./gradlew build
결과물: build/libs/itemlock-1.0.0.jar

필요: Fabric Loader 0.14.21+, Fabric API (1.20.1용)
사용법: 인벤토리에서 아이템에 마우스를 올리고 Q = 잠금 토글, Shift+Q = 종류 전체 자동 잠금
