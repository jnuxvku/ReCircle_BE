FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle
RUN ./gradlew dependencies --no-daemon -q > /dev/null
COPY src src
RUN ./gradlew bootJar --no-daemon -q && java -Djarmode=tools -jar build/libs/*.jar extract --destination /app && mv /app/*.jar /app/app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app .
# One practice start records the loaded classes, so real starts are faster on a small server
RUN java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar app.jar > /dev/null
USER nobody
# Sized for 512 MB of memory, of which the photo classifier takes about 100 outside the Java heap
ENV MALLOC_ARENA_MAX=2
ENV JAVA_TOOL_OPTIONS="-XX:SharedArchiveFile=app.jsa -XX:TieredStopAtLevel=1 -XX:+UseSerialGC -Xss512k -XX:MaxRAMPercentage=38 -XX:MaxMetaspaceSize=160m"
CMD ["java", "-jar", "app.jar"]
