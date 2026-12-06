FROM mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00
ARG RELEASE_SHA
LABEL org.opencontainers.image.source="https://github.com/VWINDQ/Backhaul-Connect" org.opencontainers.image.revision=$RELEASE_SHA
# Runtime uses classic mysql/mysqldump and already runs as mysql. Remove unused
# Shell/Python and root-only gosu instead of shipping their vulnerable code.
# SQLite stays for libdnf/GnuPG's dependency chain; pin its official maintenance fix.
USER root
RUN microdnf remove -y mysql-shell && \
    microdnf install -y sqlite-libs-3.34.1-12.el9_9 && \
    microdnf clean all && rm /usr/local/bin/gosu && \
    rpm -q mysql-community-server-minimal-8.4.13.1-1.el9 && \
    test -x /usr/bin/mysql && test -x /usr/bin/mysqldump
# Image-owned permissions avoid executable bind-mount emulation differences.
COPY --chmod=0444 deployment/mysql/init-users.sh /docker-entrypoint-initdb.d/20-backhaul-users.sh
USER mysql
