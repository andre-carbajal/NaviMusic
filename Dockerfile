FROM --platform=$BUILDPLATFORM maven:3.9.12-eclipse-temurin-25-alpine AS build

ARG TARGETARCH

WORKDIR /app

COPY pom.xml .

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress package -Dmaven.test.skip=true

RUN set -eux; \
    case "$TARGETARCH" in \
        amd64) NATIVE_DIR="linux-x86-64" ;; \
        arm64) NATIVE_DIR="linux-aarch64" ;; \
        *) echo "Unsupported TARGETARCH: $TARGETARCH" >&2; exit 1 ;; \
    esac; \
    java -Djarmode=tools -jar /app/target/NaviMusic-*.jar extract --destination /app/extracted; \
    mv /app/extracted/NaviMusic-*.jar /app/extracted/NaviMusic.jar; \
    rm -f /app/extracted/lib/jdave-native-win-*.jar /app/extracted/lib/jdave-native-darwin-*.jar; \
    for f in /app/extracted/lib/jdave-native-linux-*.jar; do \
        case "$(basename "$f")" in \
            jdave-native-"$NATIVE_DIR"-*) ;; \
            *) rm -f "$f" ;; \
        esac; \
    done; \
    for f in /app/extracted/lib/lavaplayer-natives-*.jar /app/extracted/lib/opus-java-natives-*.jar; do \
        [ -f "$f" ] || continue; \
        tmp=$(mktemp -d); \
        (cd "$tmp" && jar xf "$f"); \
        for d in "$tmp"/natives/*; do \
            [ "$(basename "$d")" = "$NATIVE_DIR" ] || rm -rf "$d"; \
        done; \
        jar cf "$f" -C "$tmp" .; \
        rm -rf "$tmp"; \
    done

FROM eclipse-temurin:25-jdk-noble AS jre-build

RUN jlink \
    --add-modules java.base,java.desktop,java.instrument,java.logging,java.management,java.naming,java.net.http,java.prefs,java.scripting,java.security.jgss,java.sql,java.xml,jdk.crypto.ec,jdk.management,jdk.net,jdk.unsupported \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=zip-9 \
    --output /javaruntime

FROM gcr.io/distroless/cc-debian13:nonroot

ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"

WORKDIR /app

COPY --from=jre-build /javaruntime /opt/java/openjdk
COPY --from=build --chown=nonroot:nonroot /app/extracted /app

ENTRYPOINT ["/opt/java/openjdk/bin/java", "-XX:MaxRAMPercentage=80.0", "--enable-native-access=ALL-UNNAMED", "-jar", "/app/NaviMusic.jar", "nogui", "--spring.profiles.active=prod"]
