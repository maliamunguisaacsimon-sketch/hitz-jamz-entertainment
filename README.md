
name: Build HITZ JAMZ Android APK

on:
  workflow_dispatch:
  push:
    branches:
      - main

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up Java
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Extract Android project
        run: |
          mkdir -p extracted
          PROJECT_DIR=""

          for archive in hitz-jamz.zip hitz-jamz\ \(1\).zip; do
            if [ -f "$archive" ]; then
              mkdir -p "extracted/project"
              unzip -oq "$archive" -d extracted/project
              FOUND=$(find extracted/project -name gradlew -type f -print -quit)
              if [ -n "$FOUND" ]; then
                PROJECT_DIR=$(dirname "$FOUND")
                break
              fi
            fi
          done

          if [ -z "$PROJECT_DIR" ] && [ -f gradlew ]; then
            PROJECT_DIR="."
          fi

          if [ -z "$PROJECT_DIR" ]; then
            echo "Android Gradle project not found"
            exit 1
          fi

          echo "PROJECT_DIR=$PROJECT_DIR" >> "$GITHUB_ENV"

      - name: Build APK
        run: |
          cd "$PROJECT_DIR"
          chmod +x gradlew
          ./gradlew assembleDebug

      - name: Prepare APK
        run: |
          mkdir -p output
          find "$PROJECT_DIR" -path "*/build/outputs/apk/debug/*.apk" -type f -exec cp {} output/HITZ-JAMZ-ENTERTAINMENT.apk \; -quit
          test -s output/HITZ-JAMZ-ENTERTAINMENT.apk

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: HITZ-JAMZ-ANDROID-APK
          path: output/HITZ-JAMZ-ENTERTAINMENT.apk
