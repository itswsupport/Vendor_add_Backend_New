# VAS backend (Vendor_add_new) — Spring Boot 4.1 on Java 21, packaged as an executable jar and
# run with `java -jar`. Same shape as the AMS backend image (Maven builder -> slim JRE runner).
#
# Build:
#   docker build -t vas-backend .
# The jar is built inside the image, so no `./mvnw package` beforehand.

# ---------------------------------------------------------------------------
# builder
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

# No `RUN --mount=type=cache` here: the Jenkins server's Docker has no BuildKit (buildx), and
# the legacy builder rejects --mount. Instead the dependencies get their own layer: pom.xml is
# copied alone first, so as long as it is unchanged Docker reuses the downloaded ~/.m2 from
# cache and a code-only change does not re-download anything.
COPY pom.xml ./
RUN mvn -B dependency:go-offline

COPY src ./src

# -DskipTests: the project has no src/test today; if tests are added that start the Spring
# context, they would open the database at 192.168.100.30:3309/db_ems, which a build machine
# cannot be assumed to reach. (Tests are also skipped in the Jenkins "Build" stage for now.)
RUN mvn -B -DskipTests package

# pom.xml sets <finalName>vendor-addition</finalName> -> target/vendor-addition.jar (no version
# in the name). Copied to app.jar for the runtime stage. The sibling vendor-addition.jar.original
# that spring-boot-maven-plugin leaves behind is not copied.
RUN cp target/vendor-addition.jar /build/app.jar

# ---------------------------------------------------------------------------
# runner
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runner
WORKDIR /app

LABEL maintainer="ruchatest4@gmail.com"
LABEL description="VAS (Vendor Addition System) Spring Boot backend"
LABEL version="1.0"

# curl for the healthcheck; tzdata because Alpine ships no zoneinfo database and without it
# the TZ below is silently ignored and the JVM stays on UTC.
RUN apk add --no-cache curl tzdata

# Every request / approval is stamped with the JVM clock (reg_date, reg_time, the approval
# history date and time, the Vendor Addition No. year). A container defaults to UTC, 5h30m
# behind IST — enough to put yesterday's date on an evening request.
ENV TZ=Asia/Kolkata

# application.properties: server.port=8094 and server.servlet.context-path=/vendor. The UI
# proxies /vas/api/* to http://vas-backend:8094/vendor/* (BACKEND_ORIGIN in the UI
# Jenkinsfile), so the two must match.
ENV SERVER_PORT=8094

# Heap as a percentage of the container's memory limit (the Jenkinsfile runs it with -m).
# egd: non-blocking SecureRandom, so startup does not stall on a container with little entropy.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

# Run as a non-root user with a FIXED uid/gid (1001), so the host's upload folder can be given
# to exactly this user (see the upload note below).
RUN addgroup -S -g 1001 spring && adduser -S -u 1001 -G spring spring

# ATTACHMENTS: app.upload-dir=/upload/vendor/ — every request's files are stored as
# /upload/vendor/<request id>/<file name>, the same layout the old backend used. The Jenkinsfile
# bind-mounts the host's /upload/vendor here, so the files survive a redeploy and the existing
# attachments stay readable. The folder is created here only so the app starts without a mount
# (it is empty then and every file is lost with the container).
RUN mkdir -p /upload/vendor && chown -R spring:spring /upload/vendor

COPY --from=builder --chown=spring:spring /build/app.jar ./app.jar

USER spring
EXPOSE 8094

# Database credentials and the token secret are NOT baked in — Spring's relaxed binding
# overrides application.properties at run time, e.g.
#   docker run -e SPRING_DATASOURCE_URL=... -e SPRING_DATASOURCE_PASSWORD=... \
#              -e APP_AUTH_TOKEN_SECRET=... -e APP_LOGIN_PASSWORD_VERIFY=false ...
# See docker-compose.yml and the Jenkinsfile Deploy stage.

# There is no health endpoint, and every API but /auth/login and /auth/logout needs a sign-in
# token, so the probe signs in as employee 999999999 — a code that does not exist. /auth/login
# is open, and looking that code up is a real database query:
#
#   HTTP 401  "User not found." — the query RAN, the database is reachable   → healthy
#   HTTP 500 / 503            — the database is unreachable                   → unhealthy
#
# 127.0.0.1 rather than localhost, so the probe cannot resolve to ::1 and miss a server bound
# only on IPv4.
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
   CMD test "$(curl -s -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' -d '{"empCode":999999999,"password":"healthcheck"}' http://127.0.0.1:${SERVER_PORT}/vendor/auth/login)" = "401" || exit 1

# sh -c so JAVA_OPTS is word-split by the shell rather than passed as one argument.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
