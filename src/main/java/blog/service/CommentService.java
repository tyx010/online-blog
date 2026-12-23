package blog.service;

import blog.dao.CommentDao;
import blog.model.Comment;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import blog.model.CommentOwner;
@Service
public class CommentService {

    private final ArticleService articleService;
    private final CommentDao commentDao;

    public CommentService(ArticleService articleService, CommentDao commentDao) {
        this.articleService = articleService;
        this.commentDao = commentDao;
    }

    public List<Comment> getComments(long articleId) {
        articleService.getArticle(articleId);
        return commentDao.findByArticleId(articleId);
    }

    public void createComment(long articleId, long authorId, String content) {
        if (content == null || content.isBlank() || content.strip().length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "评论不能为空，且最多 1000 个字符");
        }

        articleService.getArticle(articleId);
        commentDao.insert(articleId, authorId, content.strip());
    }
    public void deleteComment(long commentId, long userId, String role) {
        CommentOwner comment = commentDao.findOwnerById(commentId);

        if (comment == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "评论不存在");
        }

        boolean isOwner = Long.valueOf(userId).equals(comment.authorId());
        boolean isAdmin = "ADMIN".equals(role);

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "只能删除自己的评论");
        }

        int deletedRows = commentDao.deleteById(commentId);
        if (deletedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "评论不存在");
        }
    }
}