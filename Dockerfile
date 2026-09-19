FROM --platform=$BUILDPLATFORM maven:3.9.12-eclipse-temurin-25-alpine AS build

WORKDIR /app

COPY pom.xml .

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN addgroup --system appgroup \
    && adduser --system --ingroup appgroup appuser

COPY --from=build --chown=appuser:appgroup /app/target/NaviMusic-*.jar /app/NaviMusic.jar

USER appuser

ENV JAVA_OPTS="-XX:MaxRAMPercentage=80.0 --enable-native-access=ALL-UNNAMED"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/NaviMusic.jar nogui --spring.profiles.active=prod \"$@\"", "--"]
