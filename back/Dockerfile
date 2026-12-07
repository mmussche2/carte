# Image d'exécution : le jar est construit par le pipeline (job mvn-build) puis copié ici.
FROM eclipse-temurin:21-jre
RUN useradd --system --create-home app
USER app
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 8080
# Configuration par variables d'environnement : DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, ADMIN_USERNAME, ADMIN_PASSWORD,
# CASSEROLES_ENABLED, ANTHROPIC_API_KEY, CASSEROLES_CRON, CASSEROLES_MODEL, CASSEROLES_MAX_DEPUTES
ENTRYPOINT ["java", "-jar", "app.jar"]
