FROM gradle:8-jdk21 AS build
WORKDIR /app
COPY . .
RUN ./gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
COPY --from=build /app/src/main/jte ./src/main/jte
RUN mkdir -p unpacked && cd unpacked && jar -xf ../app.jar && rm ../app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "MAIN_CLASS=$(grep '^Start-Class:' unpacked/META-INF/MANIFEST.MF | awk '{print $2}' | tr -d '\r') && exec java -cp 'unpacked/BOOT-INF/classes:unpacked/BOOT-INF/lib/*' $MAIN_CLASS"]
