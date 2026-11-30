# 1단계: 빌드 스테이지 (JDK 25)
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /app

# 의존성 캐싱을 위해 Gradle 설정 파일만 먼저 복사
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon

# 소스 코드 복사 및 JAR 빌드
COPY src src
RUN ./gradlew bootJar -x test --no-daemon

# 2단계: 실행 스테이지 (JRE 25 - 이미지 경량화)
FROM eclipse-temurin:25-jre
WORKDIR /app

# 타임존 설정 (한국 시간)
ENV TZ=Asia/Seoul

# 빌드된 bootJar 복사 (plain.jar 제외)
COPY --from=builder /app/build/libs/*-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]