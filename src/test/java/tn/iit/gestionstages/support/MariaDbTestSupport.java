package tn.iit.gestionstages.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Controle la cible avant toute creation ou suppression de schema par Hibernate. */
public final class MariaDbTestSupport {

    private static final String BASE = "gestion_stages_persistence_test";

    private MariaDbTestSupport() {}

    public static void configurer(DynamicPropertyRegistry registry) {
        String host = System.getenv().getOrDefault("MARIADB_TEST_HOST", "localhost");
        String port = System.getenv().getOrDefault("MARIADB_TEST_PORT", "3306");
        String user = System.getenv("MARIADB_TEST_USER");
        String password = System.getenv("MARIADB_TEST_PASSWORD");
        if (!"true".equals(System.getenv("RUN_MARIADB_TESTS"))
                || !host.matches("[A-Za-z0-9.-]+") || !port.matches("[0-9]{1,5}")
                || user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Configuration de la base MariaDB de test incomplète.");
        }
        String url = "jdbc:mariadb://" + host + ":" + port + "/" + BASE;
        verifier(url, user, password);
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.driver-class-name", () -> "org.mariadb.jdbc.Driver");
        registry.add("spring.datasource.username", () -> user);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.datasource.hikari.connection-init-sql", () ->
                "SET SESSION sql_mode = 'STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,"
                        + "ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION', SESSION innodb_lock_wait_timeout = 5");
    }

    private static void verifier(String url, String user, String password) {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            if (!"MariaDB".equals(connection.getMetaData().getDatabaseProductName())
                    || !BASE.equals(connection.getCatalog())) {
                throw new IllegalStateException("La base doit être la MariaDB dédiée aux tests.");
            }
            try (var statement = connection.createStatement();
                    ResultSet grants = statement.executeQuery("SHOW GRANTS")) {
                boolean droitBase = false;
                while (grants.next()) {
                    String grant = grants.getString(1);
                    if (grant.startsWith("GRANT USAGE ON *.* TO ")) {
                        continue;
                    }
                    if (!grant.contains(" ON `" + BASE + "`.* TO ") || grant.contains("WITH GRANT OPTION")) {
                        throw new IllegalStateException("Le compte MariaDB de test doit être limité à sa base.");
                    }
                    droitBase = true;
                }
                if (!droitBase) {
                    throw new IllegalStateException("Droits manquants sur la base MariaDB de test.");
                }
            }
            try (var statement = connection.createStatement();
                    ResultSet result = statement.executeQuery("SELECT @@collation_database, @@default_storage_engine")) {
                if (!result.next() || !"utf8mb4_bin".equalsIgnoreCase(result.getString(1))
                        || !"InnoDB".equalsIgnoreCase(result.getString(2))) {
                    throw new IllegalStateException("Préparer la base de test en utf8mb4_bin avec InnoDB.");
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Connexion impossible à la base MariaDB dédiée aux tests.", ex);
        }
    }
}
