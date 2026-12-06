# ---------- Etapa 1: compilar el .jar con Gradle ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primero el wrapper y la configuracion, para que Docker reutilice las dependencias descargadas
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
# gradlew esta en Git sin permiso de ejecucion, por eso se llama con "sh"
RUN sh ./gradlew --no-daemon dependencies > /dev/null

# Luego el codigo fuente y se genera el .jar ejecutable (sin correr los tests)
COPY src ./src
RUN sh ./gradlew --no-daemon bootJar -x test

# ---------- Etapa 2: imagen liviana solo para ejecutar ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/stockmulti-backend-0.0.1-SNAPSHOT.jar app.jar

# Render entrega el puerto en la variable PORT; application.yaml ya la lee (por defecto 8080)
EXPOSE 8080
# El plan gratis de Render tiene 512 MB de RAM: se limita la memoria de Java para no pasarse
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
