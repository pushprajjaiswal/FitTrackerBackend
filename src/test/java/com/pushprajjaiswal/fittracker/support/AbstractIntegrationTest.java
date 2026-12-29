package com.pushprajjaiswal.fittracker.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for tests that need to run against a real PostgreSQL, not a
 * mocked repository. Every unit test in this project mocks its repository
 * layer, which means nothing anywhere exercises real SQL, real transaction
 * boundaries, or the database's own constraints - and that gap is exactly
 * how two defects shipped past a fully green suite: a query that mocked
 * fine but crashed against real Postgres with "function lower(bytea) does
 * not exist", and a refresh-token revocation whose unit test asserts a mock
 * was called, not that the row was actually revoked.
 *
 * <p>{@code @ServiceConnection} (Spring Boot 3.1+) is what makes this
 * low-ceremony: it reads the running container's JDBC URL, username and
 * password and wires them into the Spring context itself, so there is no
 * {@code @DynamicPropertySource} boilerplate to keep in sync by hand.
 * Flyway then runs its real migrations against the container on context
 * startup, and {@code ddl-auto: validate} genuinely validates something.
 *
 * <p>The container field is {@code static}, declared once here in the
 * shared base class, and started in a {@code static} initializer rather than
 * with Testcontainers' {@code @Testcontainers}/{@code @Container} JUnit 5
 * extension - deliberately. That extension's lifecycle is scoped per test
 * class: even though a {@code static} field is one JVM-wide object shared by
 * every subclass, {@code @Container} makes the extension call
 * {@code .stop()} on it in {@code afterAll} once the *first* test class
 * finishes. Every subsequent subclass then inherits a reference to an
 * already-stopped container and fails with "Connection refused" - which is
 * exactly what happened here the first time this class shipped, caught the
 * same way everything else in this file was caught: by actually running two
 * integration test classes together, not just one in isolation. Starting it
 * by hand, with no {@code @Container} annotation for the extension to manage,
 * is the documented Testcontainers "singleton container" pattern: the
 * container lives for the whole JVM and Testcontainers' Ryuk reaper cleans
 * it up when the process exits, with nothing here ever calling
 * {@code .stop()} itself.
 *
 * <p>{@code webEnvironment = RANDOM_PORT} boots a real embedded server and
 * exposes {@link TestRestTemplate}, so subclasses exercise the actual HTTP
 * stack - the real {@code JwtAuthenticationFilter}, the real
 * {@code SecurityFilterChain}, real transaction commit/rollback semantics -
 * rather than a servlet-mocking shortcut. That is required for the
 * refresh-token regression test this base class exists for: the bug is a
 * transaction-boundary bug, and a mocked servlet context has no
 * transactions to get wrong.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    static {
        POSTGRES.start();
    }

    @Autowired
    protected TestRestTemplate restTemplate;

    /**
     * Auth endpoints legitimately answer a POST with 401 - a bad login, or a
     * replayed refresh token, both exercised by real tests here. The JDK's
     * default {@code HttpURLConnection}, which {@link TestRestTemplate} uses
     * unless told otherwise, cannot handle that combination: on any 401 it
     * tries to retry the connection for authentication, and if the POST body
     * was already sent in chunked/streaming mode it has nothing left to
     * resend, so it throws {@code HttpRetryException("cannot retry due to
     * server authentication, in streaming mode")} instead of just handing
     * back the 401. Apache HttpClient doesn't share that quirk, so swapping
     * the request factory sidesteps the bug entirely - and it's a normal,
     * supported production-grade client besides, not a workaround-only one.
     */
    @BeforeEach
    void useApacheHttpClientToAvoidJdk401RetryBug() {
        restTemplate.getRestTemplate().setRequestFactory(new HttpComponentsClientHttpRequestFactory());
    }
}
