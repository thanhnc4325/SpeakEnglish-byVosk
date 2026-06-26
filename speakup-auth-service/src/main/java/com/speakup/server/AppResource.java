package com.speakup.server;

import com.speakup.server.dto.AuthDtos.AuthRequest;
import com.speakup.server.dto.AuthDtos.AuthResponse;
import com.speakup.server.dto.AuthDtos.CreateUserRequest;
import com.speakup.server.dto.AuthDtos.UpdateLanguageRequest;
import com.speakup.server.dto.AuthDtos.UpdateProfileRequest;
import com.speakup.server.dto.AuthDtos.UserDto;
import com.speakup.server.dto.NotificationDtos.NotificationDto;
import com.speakup.server.dto.NotificationDtos.SendNotificationRequest;
import com.speakup.server.service.NotificationService;
import com.speakup.server.service.UserService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class AppResource {
    @Inject
    UserService userService;

    @Inject
    NotificationService notificationService;

    @GET
    @Path("/health")
    public Map<String, String> health() {
        return Map.of("service", "speakup-auth-service", "status", "UP");
    }

    @POST
    @Path("/auth/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(AuthRequest request) {
        return userService.authenticate(request.username(), request.password())
                .map(user -> Response.ok(new AuthResponse(user, "dev-token-" + user.username())).build())
                .orElseGet(() -> Response.status(Response.Status.UNAUTHORIZED)
                        .entity(Map.of("message", "Invalid username or password"))
                        .build());
    }

    @GET
    @Path("/me")
    public UserDto me() {
        return userService.defaultUser();
    }

    @GET
    @Path("/users")
    public List<UserDto> users() {
        return userService.users();
    }

    @GET
    @Path("/users/deleted")
    public List<UserDto> deletedUsers() {
        return userService.deletedUsers();
    }

    @POST
    @Path("/users")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createUser(CreateUserRequest request) {
        try {
            return Response.status(Response.Status.CREATED)
                    .entity(userService.createUser(request))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @PUT
    @Path("/users/{id}/profile")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response updateProfile(@PathParam("id") int id, UpdateProfileRequest request) {
        try {
            return Response.ok(userService.updateProfile(id, request)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @PUT
    @Path("/users/{id}/language")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response updateLanguage(@PathParam("id") int id, UpdateLanguageRequest request) {
        try {
            return Response.ok(userService.updateLanguage(id, request)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @DELETE
    @Path("/users/{id}")
    public Response deleteUser(@PathParam("id") int id) {
        try {
            userService.deleteUser(id);
            return Response.noContent().build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @PUT
    @Path("/users/{id}/restore")
    public Response restoreUser(@PathParam("id") int id) {
        try {
            userService.restoreUser(id);
            return Response.noContent().build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/notifications")
    public List<NotificationDto> notifications() {
        return notificationService.history(30);
    }

    @POST
    @Path("/notifications")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response sendNotification(SendNotificationRequest request) {
        try {
            return Response.status(Response.Status.CREATED)
                    .entity(notificationService.send(request))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/users/{id}/notifications")
    public List<NotificationDto> userNotifications(@PathParam("id") int id) {
        return notificationService.forUser(id, 20);
    }

    @PUT
    @Path("/users/{id}/notifications/read")
    public Response markUserNotificationsRead(@PathParam("id") int id) {
        notificationService.markReadForUser(id);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/notifications/{id}")
    public Response deleteNotification(@PathParam("id") int id) {
        try {
            notificationService.deleteNotification(id);
            return Response.noContent().build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", e.getMessage()))
                    .build();
        }
    }
}
