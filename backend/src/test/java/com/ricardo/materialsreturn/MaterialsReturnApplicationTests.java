package com.ricardo.materialsreturn;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class MaterialsReturnApplicationTests {

    @Autowired
    private DataSource dataSource;

    @Test
    void shouldLoadContextUsingTestDatabase() throws Exception {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT current_database()")) {

            result.next();
            assertEquals("materials_return_test", result.getString(1));
        }
    }
}
