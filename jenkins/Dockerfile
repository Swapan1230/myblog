# Jenkins with every tool the pipeline needs.
FROM jenkins/jenkins:lts-jdk25
USER root

COPY --from=maven:3.9-eclipse-temurin-25 /usr/share/maven /usr/share/maven
COPY --from=node:22-trixie-slim /usr/local /usr/local
COPY --from=docker:29-cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:29-cli /usr/local/libexec/docker/cli-plugins /usr/local/libexec/docker/cli-plugins
COPY --from=grafana/k6:2.4.0 /usr/bin/k6 /usr/local/bin/k6
COPY --from=amazon/aws-cli:latest /usr/local/aws-cli /usr/local/aws-cli
ARG TARGETARCH
ADD --unpack=true https://github.com/opentofu/opentofu/releases/download/v1.13.13/tofu_1.13.13_linux_${TARGETARCH}.tar.gz /opt/tofu/
RUN ln -s /opt/tofu/tofu /usr/local/bin/tofu \
 && ln -s /usr/share/maven/bin/mvn /usr/local/bin/mvn \
 && ln -s /usr/local/aws-cli/v2/current/bin/aws /usr/local/bin/aws \
 && apt-get update && apt-get install -y --no-install-recommends jq && rm -rf /var/lib/apt/lists/*

# Keep this version equal to the one in tests/e2e/package.json.
ENV PLAYWRIGHT_BROWSERS_PATH=/opt/browsers
RUN npx --yes playwright@1.66.1 install --with-deps chromium

COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt

COPY jenkins.yaml /usr/share/jenkins/jenkins.yaml
ENV CASC_JENKINS_CONFIG=/usr/share/jenkins/jenkins.yaml
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"
