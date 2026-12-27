package io.github.yubrajsahoo.vision.expensecoreapi.config;

import org.h2.tools.Server;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Starts an H2 TCP server in the {@code dev} profile (rejecting remote connections by
 * default without {@code -tcpAllowOthers}) so both the application and local database
 * clients can connect via {@code jdbc:h2:tcp://localhost:<port>/./data/expensedb}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Configuration
@Profile("dev")
public class H2TcpServerConfig {

    private static final String H2_TCP_SERVER_BEAN = "h2TcpServer";
    private static final String DATA_SOURCE_BEAN = "dataSource";

    /**
     * Creates and manages the H2 TCP server lifecycle with remote connections disabled
     * by default (no {@code -tcpAllowOthers} flag).
     *
     * @param port TCP port to listen on (defaults to {@code 9092})
     * @return started H2 TCP {@link Server} instance
     * @throws SQLException if the TCP server fails to initialize
     */
    @Bean(name = H2_TCP_SERVER_BEAN, initMethod = "start", destroyMethod = "stop")
    public Server h2TcpServer(@Value("${h2.tcp.port:9092}") String port) throws SQLException {
        return Server.createTcpServer(
                "-tcp",
                "-tcpPort", port,
                "-baseDir", ".",
                "-ifNotExists"
        );
    }

    /**
     * Ensures the Spring {@code dataSource} initializes after {@code h2TcpServer} so the
     * TCP endpoint is listening before JDBC connections are opened.
     *
     * @return post-processor registering the bean dependency
     */
    @Bean
    public static BeanFactoryPostProcessor h2DataSourceDependsOnTcpServer() {
        return beanFactory -> {
            if (!beanFactory.containsBeanDefinition(DATA_SOURCE_BEAN)) {
                return;
            }
            BeanDefinition dataSourceDef = beanFactory.getBeanDefinition(DATA_SOURCE_BEAN);
            String[] existing = dataSourceDef.getDependsOn();
            if (existing == null || existing.length == 0) {
                dataSourceDef.setDependsOn(H2_TCP_SERVER_BEAN);
            } else {
                Set<String> dependencies = new LinkedHashSet<>(Arrays.asList(existing));
                dependencies.add(H2_TCP_SERVER_BEAN);
                dataSourceDef.setDependsOn(dependencies.toArray(String[]::new));
            }
        };
    }
}
