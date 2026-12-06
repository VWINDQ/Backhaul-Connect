FROM mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00
# Image-owned permissions avoid executable bind-mount emulation differences.
COPY --chmod=0444 deployment/mysql/init-users.sh /docker-entrypoint-initdb.d/20-backhaul-users.sh
USER mysql
