package com.ricardo.materialsreturn;

import java.util.Arrays;
import org.flywaydb.core.Flyway;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MaterialsReturnApplication {

    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--migrate")) {
            if (args.length != 1) {
                throw new IllegalArgumentException(
                        "Use --migrate sem outros argumentos."
                );
            }

            migrateDatabase();
            return;
        }

        SpringApplication.run(MaterialsReturnApplication.class, args);
    }

    private static void migrateDatabase() {
        String url = requiredEnvironment("MIGRATION_DB_URL");
        String username = requiredEnvironment("MIGRATION_DB_USERNAME");
        String password = requiredEnvironment("MIGRATION_DB_PASSWORD");

        Flyway.configure()
                .dataSource(url, username, password)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        System.out.println("Migracoes concluidas com sucesso.");
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Configure a variavel " + name + "."
            );
        }

        return value;
    }
}
