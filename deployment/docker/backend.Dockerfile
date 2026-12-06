# syntax=docker/dockerfile:1@sha256:572cebbc2b15e6f84c077742952674889cb63cd5e9b80abdffcbe587b6f19183
FROM --platform=$BUILDPLATFORM eclipse-temurin:21.0.13.1_2-jdk-noble@sha256:43151467884a80872f6b3683c08969a8d07188ce3d0c357da52bb7e931c350c1 AS build
RUN apt-get update && apt-get install -y --no-install-recommends python3 ca-certificates && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
COPY backend/pom.xml backend/mvnw backend/
COPY backend/.mvn backend/.mvn
COPY scripts/backend.py scripts/bootstrap-maven.py scripts/
COPY backend/src backend/src
# Testcontainers regression runs outside this build in the mandatory validation gate, without mounting Docker into images.
RUN --mount=type=cache,target=/workspace/.local-tools/m2 --mount=type=cache,target=/workspace/.local-tools/maven-distributions python3 scripts/bootstrap-maven.py && python3 scripts/backend.py -DskipTests package
COPY deployment/docker/DeploymentHealthcheck.java /health/DeploymentHealthcheck.java
RUN javac -d /health /health/DeploymentHealthcheck.java

FROM eclipse-temurin:21.0.13.1_2-jre-noble@sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443
ARG RELEASE_SHA
ARG RELEASE_VARIANT=primary
LABEL org.opencontainers.image.source="https://github.com/VWINDQ/Backhaul-Connect" org.opencontainers.image.revision=$RELEASE_SHA com.backhaul.release.variant=$RELEASE_VARIANT
RUN groupadd --gid 10001 backhaul && useradd --uid 10001 --gid 10001 --no-create-home --shell /usr/sbin/nologin backhaul
WORKDIR /app
COPY --from=build --chmod=0444 /workspace/backend/target/backend-0.0.1.jar /app/backend.jar
COPY --from=build --chmod=0444 /health/DeploymentHealthcheck.class /app/health/DeploymentHealthcheck.class
COPY --chmod=0444 deployment/config/application-deployment.yaml /app/config/application-deployment.yaml
COPY --chmod=0555 deployment/docker/backend-entrypoint.sh /app/entrypoint.sh
RUN chmod 0555 /app /app/config /app/health
ENV SPRING_PROFILES_ACTIVE=deployment SPRING_CONFIG_ADDITIONAL_LOCATION=file:/app/config/ SERVER_PORT=8080 HOME=/tmp
USER 10001:10001
EXPOSE 8080
STOPSIGNAL SIGTERM
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=6 CMD ["java","-Xms8m","-Xmx32m","-cp","/app/health","DeploymentHealthcheck"]
ENTRYPOINT ["/app/entrypoint.sh"]
