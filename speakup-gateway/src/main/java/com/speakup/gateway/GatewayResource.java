package com.speakup.gateway;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Path("/api")
public class GatewayResource {
    private static final Set<String> FORWARDED_HEADERS = Set.of(
            HttpHeaders.AUTHORIZATION.toLowerCase(Locale.ROOT),
            HttpHeaders.CONTENT_TYPE.toLowerCase(Locale.ROOT),
            "target-text"
    );

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @ConfigProperty(name = "speakup.gateway.auth-service")
    String authServiceUrl;

    @ConfigProperty(name = "speakup.gateway.learning-service")
    String learningServiceUrl;

    @GET
    @Path("/health")
    public Map<String, Object> health() {
        return Map.of(
                "service", "speakup-gateway",
                "status", "UP",
                "routes", Map.of(
                        "auth", authServiceUrl,
                        "learning", learningServiceUrl
                )
        );
    }

    @GET
    @Path("/{path:.*}")
    public Response get(@PathParam("path") String path, @Context UriInfo uriInfo, @Context HttpHeaders headers) {
        return proxy("GET", path, uriInfo, headers, null);
    }

    @POST
    @Path("/{path:.*}")
    public Response post(@PathParam("path") String path, @Context UriInfo uriInfo, @Context HttpHeaders headers, byte[] body) {
        return proxy("POST", path, uriInfo, headers, body);
    }

    @PUT
    @Path("/{path:.*}")
    public Response put(@PathParam("path") String path, @Context UriInfo uriInfo, @Context HttpHeaders headers, byte[] body) {
        return proxy("PUT", path, uriInfo, headers, body);
    }

    @DELETE
    @Path("/{path:.*}")
    public Response delete(@PathParam("path") String path, @Context UriInfo uriInfo, @Context HttpHeaders headers) {
        return proxy("DELETE", path, uriInfo, headers, null);
    }

    @OPTIONS
    @Path("/{path:.*}")
    public Response options() {
        return Response.noContent().build();
    }

    private Response proxy(String method, String path, UriInfo uriInfo, HttpHeaders headers, byte[] body) {
        String normalizedPath = path == null ? "" : path;
        URI target = targetUri(normalizedPath, uriInfo);

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(target)
                .timeout(Duration.ofSeconds(30));
        forwardHeaders(headers, requestBuilder);

        if (body == null) {
            requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            requestBuilder.method(method, HttpRequest.BodyPublishers.ofByteArray(body));
        }

        try {
            HttpResponse<byte[]> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofByteArray());
            Response.ResponseBuilder builder = Response.status(response.statusCode());
            response.headers().firstValue(HttpHeaders.CONTENT_TYPE).ifPresent(builder::type);
            return builder.entity(response.body()).build();
        } catch (IOException e) {
            return Response.status(Response.Status.BAD_GATEWAY)
                    .entity("{\"message\":\"Gateway cannot reach backend service.\"}")
                    .type("application/json")
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity("{\"message\":\"Gateway request was interrupted.\"}")
                    .type("application/json")
                    .build();
        }
    }

    private URI targetUri(String path, UriInfo uriInfo) {
        String baseUrl = isAuthPath(path) ? authServiceUrl : learningServiceUrl;
        String query = uriInfo.getRequestUri().getRawQuery();
        String suffix = "/api/" + path;
        if (query != null && !query.isBlank()) {
            suffix += "?" + query;
        }
        return URI.create(baseUrl + suffix);
    }

    private boolean isAuthPath(String path) {
        return path.startsWith("auth/")
                || path.equals("me")
                || path.equals("users")
                || path.startsWith("users/")
                || path.equals("notifications")
                || path.startsWith("notifications/");
    }

    private void forwardHeaders(HttpHeaders headers, HttpRequest.Builder requestBuilder) {
        headers.getRequestHeaders().forEach((name, values) -> {
            String lowerName = name.toLowerCase(Locale.ROOT);
            if (FORWARDED_HEADERS.contains(lowerName)) {
                values.forEach(value -> requestBuilder.header(name, value));
            }
        });
    }
}
