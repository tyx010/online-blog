package blog.model;

public record LoginResponse(long id, String username, String role, String token) {
}