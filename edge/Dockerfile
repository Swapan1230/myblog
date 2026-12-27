FROM caddy:2-alpine
COPY edge/*.caddy /etc/caddy/
COPY frontend/dist /srv
ENV CADDY_CONFIG=local
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s CMD wget -qO /dev/null http://127.0.0.1:2020/ || exit 1
CMD ["sh", "-c", "exec caddy run --config /etc/caddy/$CADDY_CONFIG.caddy --adapter caddyfile"]
