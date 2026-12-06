package fr.carte.back;

import java.nio.file.Path;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/** PostGIS éphémère, initialisé avec les scripts de ../db (nécessite Docker). */
@TestConfiguration(proxyBeanMethods = false)
public class PostgisTestConfig {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgis() {
		return new PostgreSQLContainer(DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
				.withCopyFileToContainer(MountableFile.forHostPath(Path.of("../db/001_schema.sql").toAbsolutePath()),
						"/docker-entrypoint-initdb.d/001_schema.sql")
				.withCopyFileToContainer(MountableFile.forHostPath(Path.of("../db/002_data.sql").toAbsolutePath()),
						"/docker-entrypoint-initdb.d/002_data.sql");
	}
}
