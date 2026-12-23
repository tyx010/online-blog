package blog.model;

public record UserAccount(long id, String username, String passwordHash, String role) {
}