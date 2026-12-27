# The jar is built by Maven first. Nothing runs in this image build, so an Intel or AMD computer can
# build the ARM image that the AWS server needs.
FROM eclipse-temurin:25-jre-alpine
ARG SERVICE
COPY --chown=10001:10001 ${SERVICE}/target/${SERVICE}.jar /app/app.jar
USER 10001
ENV JAVA_OPTS="-XX:+UseSerialGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=50 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=3s --start-period=90s --retries=3 \
  CMD wget -qO /dev/null http://127.0.0.1:${PORT}/actuator/health || exit 1
CMD ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
