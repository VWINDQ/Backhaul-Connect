# syntax=docker/dockerfile:1@sha256:572cebbc2b15e6f84c077742952674889cb63cd5e9b80abdffcbe587b6f19183
FROM --platform=$BUILDPLATFORM node:26.0.0-bookworm-slim@sha256:3529ef69feecddd94e9c5ecd3d25a96f2f23ea40661f494f932ae2b12ab1977c AS build
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
RUN npm run lint && npm run typecheck && npm run build
COPY deployment/config/demo-notice.html /notice/demo-notice.html
COPY deployment/config/demo-notice.css /notice/demo-notice.css
# Deployment-only, constant synthetic notice; no application source, credentials or API URL injected.
RUN node --input-type=module -e "import fs from 'node:fs';let p='dist/index.html';let s=fs.readFileSync(p,'utf8');s=s.replace('</head>','<link rel=\"stylesheet\" href=\"/demo-notice.css\"></head>');s=s.replace('<body>','<body>'+fs.readFileSync('/notice/demo-notice.html','utf8'));fs.writeFileSync(p,s);fs.copyFileSync('/notice/demo-notice.css','dist/demo-notice.css');"

FROM caddy:2.11.9-alpine@sha256:003a97808e781aa9f7e75cc2f43d34d461099031faf5e20faefb9f61126836f0
# Official Alpine maintenance fixes; keep approved Caddy/application binaries unchanged.
RUN apk add --no-cache busybox=1.37.0-r32 busybox-binsh=1.37.0-r32 ssl_client=1.37.0-r32 libcrypto3=3.5.10-r0 libssl3=3.5.10-r0
ARG RELEASE_SHA
LABEL org.opencontainers.image.source="https://github.com/VWINDQ/Backhaul-Connect" org.opencontainers.image.revision=$RELEASE_SHA
RUN addgroup -g 10001 backhaul && adduser -D -u 10001 -G backhaul -H backhaul && mkdir -p /data /config && chown -R 10001:10001 /data /config
COPY --from=build --chmod=0444 /workspace/frontend/dist /srv
COPY --chmod=0444 deployment/proxy/ /etc/backhaul/
RUN find /srv /etc/backhaul -type d -exec chmod 0555 {} +
ENV XDG_DATA_HOME=/data XDG_CONFIG_HOME=/config
USER 10001:10001
EXPOSE 8080 8443
STOPSIGNAL SIGTERM
ENTRYPOINT ["caddy"]
CMD ["run","--config","/etc/backhaul/Caddyfile","--adapter","caddyfile"]
