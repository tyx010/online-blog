package blog.model;

public record CreateArticleRequest(Long categoryId, String title, String content) {
}