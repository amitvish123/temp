FROM maven:3.9.7-eclipse-temurin-22-alpine AS build
ARG WORK_DIR

RUN addgroup -S mavenuser && adduser -S mavenuser -G mavenuser \
    && mkdir -p /home/mavenuser/.m2 \
	&& mkdir -p /app \
	&& mkdir -p /app-common \
	&& chown -R mavenuser:mavenuser /home/mavenuser

WORKDIR /app-common

# Copy the pom.xml and download dependencies
COPY pf-common-interceptor/pom.xml /app-common/pom.xml

COPY pf-common-interceptor/src /app-common/src

COPY ${WORK_DIR}/pom.xml /app/pom.xml

COPY ${WORK_DIR}/src /app/src

RUN chown -R mavenuser:mavenuser /app-common \
    && chown -R mavenuser:mavenuser /app

USER mavenuser

RUN mvn clean install -Dmaven.repo.local=/home/mavenuser/.m2/repository -DskipTests

WORKDIR /app

RUN mvn -B package -Dmaven.repo.local=/home/mavenuser/.m2/repository -DskipTests

# Second stage: create the runtime image
FROM belegovgithub/eclipse-temurin:25-jre

# Set the working directory inside the container
WORKDIR /opt/bel

# Copy the JAR file from the first stage
COPY --from=build /app/target/*.jar /opt/bel

# Set default environment variables for JVM options
ENV JAVA_OPTS=""

# Define the command to run your application
CMD ["sh", "-c", "java $JAVA_OPTS -jar *.jar"]
