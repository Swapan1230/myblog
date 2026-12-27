FROM postgres:17-alpine
COPY create-databases.sh /create-databases.sh
USER postgres
ENTRYPOINT ["sh", "/create-databases.sh"]
