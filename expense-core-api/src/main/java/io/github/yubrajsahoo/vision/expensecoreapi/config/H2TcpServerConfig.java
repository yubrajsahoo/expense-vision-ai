package io.github.yubrajsahoo.vision.expensecoreapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Starts an H2 TCP server in the {@code dev} profile bound strictly to the configured
 * loopback address (default {@code 127.0.0.1}) and scoped to a dedicated data directory
 * so local database clients can connect without exposing arbitrary working-directory files.
 *
 * <p>Loads {@code org.h2.tools.Server} reflectively so H2 remains in Maven {@code runtime}
 * scope and does not leak onto the production compile classpath.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Configuration
@Profile("dev")
public class H2TcpServerConfig {

    private static final String H2_TCP_SERVER_BEAN = "h2TcpServer";
    private static final String DATA_SOURCE_BEAN = "dataSource";
    private static final String H2_SERVER_CLASS = "org.h2.tools.Server";

    /**
     * Creates and manages the H2 TCP server lifecycle with remote connections disabled
     * (no {@code -tcpAllowOthers} flag), explicit loopback socket binding via
     * {@code h2.bindAddress}, and a dedicated base directory.
     *
     * @param port        TCP port to listen on (defaults to {@code 9092})
     * @param bindAddress socket bind address (defaults to {@code 127.0.0.1})
     * @param baseDir     dedicated directory permitted for H2 database files (defaults to {@code data})
     * @return started H2 TCP server instance managed via {@code start}/{@code stop}
     * @throws IOException if the dedicated data directory cannot be created
     */
    @Bean(name = H2_TCP_SERVER_BEAN, initMethod = "start", destroyMethod = "stop")
    public Object h2TcpServer(
            @Value("${h2.tcp.port:9092}") String port,
            @Value("${h2.tcp.bind-address:127.0.0.1}") String bindAddress,
            @Value("${h2.tcp.base-dir:data}") String baseDir
    ) throws IOException {
        Path resolvedBaseDir = Path.of(baseDir).toAbsolutePath().normalize();
        Files.createDirectories(resolvedBaseDir);
        System.setProperty("h2.bindAddress", bindAddress);

        String[] args = {
                "-tcp",
                "-tcpPort", port,
                "-baseDir", resolvedBaseDir.toString(),
                "-ifNotExists"
        };
        try {
            Class<?> serverClass = Class.forName(H2_SERVER_CLASS);
            Method factoryMethod = serverClass.getMethod("createTcpServer", String[].class);
            return factoryMethod.invoke(null, (Object) args);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to initialize H2 TCP server via reflection.", ex);
        }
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
