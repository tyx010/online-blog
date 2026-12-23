package blog.controller;

import blog.common.Result;
import blog.model.Article;
import blog.service.ArticleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import blog.model.CreateArticleRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import blog.model.ArticleSummary;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping("/api/articles/{id}")
    public Result<Article> getArticle(@PathVariable("id") long id) {
        Article article = articleService.getArticle(id);
        return Result.ok(article);
    }
    @GetMapping("/api/categories/{categoryId}/articles")
    public Result<List<Article>> getArticlesByCategory(
     @PathVariable("categoryId") long categoryId) {
        List<Article> articles = articleService.getArticlesByCategory(categoryId);
        return Result.ok(articles);
    }
    @PostMapping("/api/admin/articles")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Void> createArticle(@RequestBody CreateArticleRequest request) {
        articleService.createArticle(request);
        return Result.ok(null);
    }
    @PutMapping("/api/admin/articles/{id}")
    public Result<Void> updateArticle(
            @PathVariable("id") long id,
            @RequestBody CreateArticleRequest request
    ) {
        articleService.updateArticle(id, request);
        return Result.ok(null);
    }
    @DeleteMapping("/api/admin/articles/{id}")
    public Result<Void> deleteArticle(@PathVariable("id") long id) {
        articleService.deleteArticle(id);
        return Result.ok(null);
    }

    @GetMapping("/api/articles")
    public Result<List<ArticleSummary>> getArticlePage(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        return Result.ok(articleService.getArticlePage(page, size));
    }
}