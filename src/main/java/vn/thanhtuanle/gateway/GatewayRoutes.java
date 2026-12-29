package vn.thanhtuanle.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The routing table: every public API path belongs to exactly one service. Since sub-project 3a nothing
 * falls through to a catch-all — an unclaimed path is the gateway's own 404.
 */
@Configuration(proxyBeanMethods = false)
class GatewayRoutes {

    /** Writing to the admins: the one request {@link AccessBanFilter} lets a banned client make (POST only). */
    static final String CONTACT_PATH = "/api/v1/contact";

    /** Owned by identity-service since sub-project 1b. */
    static final String[] IDENTITY_PATHS = {
            "/api/v1/auth/**", "/api/v1/users/**", "/api/v1/roles/**", "/api/v1/permissions/**", "/api/v1/security/**",
            "/api/v1/audit/identity", CONTACT_PATH};

    /** Owned by submission-service (oj-submission-service). */
    static final String[] SUBMISSION_PATHS = {"/api/v1/submissions/**", "/api/v1/languages/**", "/api/v1/judge-servers/**",
            "/api/v1/audit/submission"};

    /** A problem-scoped action owned by submission-service; routed ahead of the problem-service wildcard. */
    static final String[] SUBMISSION_PROBLEM_PATHS = {"/api/v1/problems/{slug}/rejudge"};

    /** Owned by problem-service since sub-project 2b. */
    static final String[] PROBLEM_PATHS = {
            "/api/v1/problems", "/api/v1/problems/**", "/api/v1/contests", "/api/v1/contests/**",
            "/api/v1/leaderboard", "/api/v1/audit/problem"};

    /** A user-scoped read owned by submission-service; routed ahead of identity's {@code /api/v1/users/**}; matches a UUID user id only, so {@code /users/public/stats} stays identity's. */
    static final String USER_STATS_PATH = "/api/v1/users/{userId:[0-9a-fA-F-]{36}}/stats";

    @Bean
    RouteLocator ojRoutes(RouteLocatorBuilder builder, GatewayRouteProperties props) {
        RouteLocatorBuilder.Builder routes = builder.routes()
                .route("submission-rejudge", r -> r.order(-1).path(SUBMISSION_PROBLEM_PATHS).uri(props.submissionUri()))
                .route("user-stats", r -> r.order(-1).path(USER_STATS_PATH).uri(props.submissionUri()))
                .route("identity-api", r -> r.order(0).path(IDENTITY_PATHS).uri(props.identityUri()))
                .route("problem-api", r -> r.order(0).path(PROBLEM_PATHS).uri(props.problemUri()))
                .route("submission-api", r -> r.order(0).path(SUBMISSION_PATHS).uri(props.submissionUri()));
        if (props.exposeApiDocs()) {
            routes.route("submission-api-docs", r -> r
                    .path("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                    .uri(props.submissionUri()));
        }
        return routes.build();
    }
}
