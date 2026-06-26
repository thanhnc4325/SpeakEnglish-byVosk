package com.speakup.server;

import com.speakup.server.dto.AuthDtos.AuthRequest;
import com.speakup.server.dto.AuthDtos.AuthResponse;
import com.speakup.server.dto.AuthDtos.CreateUserRequest;
import com.speakup.server.dto.AuthDtos.UpdateLanguageRequest;
import com.speakup.server.dto.AuthDtos.UpdateProfileRequest;
import com.speakup.server.dto.AuthDtos.UserDto;
import com.speakup.server.ai.AiDtos.AdminAiRequest;
import com.speakup.server.ai.AiDtos.AdminAiHistoryItem;
import com.speakup.server.ai.AiDtos.AiResponse;
import com.speakup.server.ai.AiDtos.NotificationSuggestionRequest;
import com.speakup.server.ai.AiDtos.NotificationSuggestionResponse;
import com.speakup.server.ai.AiDtos.StudentAiRequest;
import com.speakup.server.ai.AiDtos.UserReviewRequest;
import com.speakup.server.dto.ContentDtos.RoadmapLevelDto;
import com.speakup.server.dto.ContentDtos.SpeakingTopicDto;
import com.speakup.server.dto.ContentDtos.VideoDto;
import com.speakup.server.dto.NotificationDtos.NotificationDto;
import com.speakup.server.dto.NotificationDtos.SendNotificationRequest;
import com.speakup.server.dto.ProgressDtos.AudioAnalysisResponse;
import com.speakup.server.dto.ProgressDtos.FullStatsResponse;
import com.speakup.server.service.AudioAnalysisService;
import com.speakup.server.ai.AiService;
import com.speakup.server.service.ContentService;
import com.speakup.server.service.NotificationService;
import com.speakup.server.service.UserService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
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
    ContentService contentService;

    @Inject
    AudioAnalysisService audioAnalysisService;

    @Inject
    AiService aiService;

    @Inject
    NotificationService notificationService;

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
    @Path("/full-stats")
    public FullStatsResponse fullStats() {
        return contentService.fullStats();
    }

    @GET
    @Path("/me")
    public UserDto me() {
        return userService.defaultUser();
    }

    @GET
    @Path("/users")
    public Response users(@HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(userService.users()).build();
    }

    @GET
    @Path("/users/deleted")
    public Response deletedUsers(@HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(userService.deletedUsers()).build();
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
    public Response deleteUser(@PathParam("id") int id, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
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
    public Response restoreUser(@PathParam("id") int id, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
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
    public Response notifications(@HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(notificationService.history(30)).build();
    }

    @POST
    @Path("/notifications")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response sendNotification(SendNotificationRequest request, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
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
    public Response deleteNotification(@PathParam("id") int id, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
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

    @POST
    @Path("/ai/student-chat")
    @Consumes(MediaType.APPLICATION_JSON)
    public AiResponse studentChat(StudentAiRequest request) {
        return aiService.studentChat(request);
    }

    @POST
    @Path("/ai/admin-chat")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response adminChat(AdminAiRequest request, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(aiService.adminChat(request)).build();
    }

    @GET
    @Path("/ai/admin-history")
    public Response adminAiHistory(@HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(aiService.adminHistory(10)).build();
    }

    @POST
    @Path("/ai/user-review")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response userReview(UserReviewRequest request, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(aiService.userReview(request)).build();
    }

    @POST
    @Path("/ai/notification-suggestion")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response notificationSuggestion(NotificationSuggestionRequest request, @HeaderParam("Authorization") String authorization) {
        if (!isAdminRequest(authorization)) {
            return forbidden();
        }
        return Response.ok(aiService.notificationSuggestion(request)).build();
    }

    @GET
    @Path("/videos")
    public List<VideoDto> videos() {
        return contentService.videos();
    }

    @GET
    @Path("/speaking-topics")
    public List<SpeakingTopicDto> speakingTopics() {
        return contentService.speakingTopics();
    }

    @GET
    @Path("/roadmap")
    public List<RoadmapLevelDto> roadmap() {
        return contentService.roadmap();
    }

    @POST
    @Path("/analyze-audio")
    @Consumes("audio/wav")
    public AudioAnalysisResponse analyzeAudio(byte[] audioBytes, @HeaderParam("Target-Text") String targetText) {
        return audioAnalysisService.analyze(audioBytes, targetText);
    }

    private boolean isAdminRequest(String authorization) {
        String username = usernameFromDevToken(authorization);
        return "admin".equalsIgnoreCase(username) || "Blackdiamond".equalsIgnoreCase(username);
    }

    private String usernameFromDevToken(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return "";
        }
        String value = authorization.trim();
        String bearerPrefix = "Bearer ";
        if (value.regionMatches(true, 0, bearerPrefix, 0, bearerPrefix.length())) {
            value = value.substring(bearerPrefix.length()).trim();
        }
        String tokenPrefix = "dev-token-";
        if (!value.startsWith(tokenPrefix)) {
            return "";
        }
        return value.substring(tokenPrefix.length()).trim();
    }

    private Response forbidden() {
        return Response.status(Response.Status.FORBIDDEN)
                .entity(Map.of("message", "Admin permission required"))
                .build();
    }
}
