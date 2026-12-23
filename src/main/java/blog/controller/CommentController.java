package blog.controller;

import blog.common.Result;
import blog.model.Comment;
import blog.service.CommentService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import blog.auth.RequestAuth;
import blog.model.CreateCommentRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
@RestController
public class CommentController {

    private final CommentService commentService;
    private final RequestAuth requestAuth;

    public CommentController(CommentService commentService, RequestAuth requestAuth) {
        this.commentService = commentService;
        this.requestAuth = requestAuth;
    }

    @GetMapping("/api/articles/{articleId}/comments")
    public Result<List<Comment>> getComments(
            @PathVariable("articleId") long articleId) {
        return Result.ok(commentService.getComments(articleId));
    }

    @PostMapping("/api/articles/{articleId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Void> createComment(
            @PathVariable("articleId") long articleId,
            @RequestBody CreateCommentRequest body,
            HttpServletRequest request
    ) {
        RequestAuth.LoggedInUser user = requestAuth.requireUser(request);
        commentService.createComment(articleId, user.id(), body.content());
        return Result.ok(null);
    }

    @DeleteMapping("/api/comments/{commentId}")
    public Result<Void> deleteComment(
            @PathVariable("commentId") long commentId,
            HttpServletRequest request
    ) {
        RequestAuth.LoggedInUser user = requestAuth.requireUser(request);
        commentService.deleteComment(commentId, user.id(), user.role());
        return Result.ok(null);
    }
}