package blog.model;

public record Comment(long id, long articleId, String content, Long authorId) {
}