package com.zby.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Component
@ConditionalOnProperty(
        prefix = "app.startup",
        name = "verify-database",
        havingValue = "true",
        matchIfMissing = false
)
public class DatabaseStartupValidator implements ApplicationRunner {

    private final DataSource dataSource;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    @Value("${spring.datasource.username:}")
    private String datasourceUsername;

    @Value("${spring.datasource.password:}")
    private String datasourcePassword;

    public DatabaseStartupValidator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1")) {
            statement.execute();
        } catch (SQLException exception) {
            throw new IllegalStateException(buildMessage(exception), exception);
        }
    }

    private String buildMessage(SQLException exception) {
        String detail = exception.getMessage() == null ? "" : exception.getMessage();
        StringBuilder message = new StringBuilder("Database startup check failed.");
        message.append(" url=").append(datasourceUrl);
        message.append(", username=").append(datasourceUsername);

        if (detail.contains("Access denied")) {
            message.append(". MySQL rejected the configured credentials.");
            if (datasourcePassword == null || datasourcePassword.isBlank()) {
                message.append(" The current password is blank.");
            }
            message.append(" Please set SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD correctly.");
            return message.toString();
        }

        if (detail.contains("Unknown database")) {
            message.append(". The target database does not exist. Please verify SPRING_DATASOURCE_URL.");
            return message.toString();
        }

        if (detail.contains("Communications link failure") || detail.contains("Connection refused")) {
            message.append(". MySQL is unreachable. Please verify the host, port, and server status.");
            return message.toString();
        }

        message.append(". Root cause: ").append(detail);
        return message.toString();
    }
}
