ARG JAVA_RUNTIME_IMAGE=public.ecr.aws/amazoncorretto/amazoncorretto:8
FROM ${JAVA_RUNTIME_IMAGE}

ARG SERVICE

WORKDIR /app
COPY --chown=10001:10001 deploy/docker/artifacts/${SERVICE}.jar /app/app.jar
COPY --chown=10001:10001 deploy/docker/healthcheck.sh /app/healthcheck.sh
RUN chmod 0555 /app/healthcheck.sh

USER 10001:10001
ENV TZ=Asia/Shanghai

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

