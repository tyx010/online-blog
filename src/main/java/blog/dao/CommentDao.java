package blog.dao;

import blog.model.Comment;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import blog.model.CommentOwner;
import org.apache.ibatis.annotations.Delete;
@Mapper
public interface CommentDao {

    @Select("""
       SELECT id, article_id AS articleId, content, author_id AS authorId
        FROM comments
        WHERE article_id = #{articleId}
        ORDER BY id DESC
        """)
    List<Comment> findByArticleId(@Param("articleId") long articleId);

    @Insert("""
        INSERT INTO comments (article_id, author_id, content)
        VALUES (#{articleId}, #{authorId}, #{content})
        """)
    void insert(
            @Param("articleId") long articleId,
            @Param("authorId") long authorId,
            @Param("content") String content
    );
    @Select("""
        SELECT id, author_id AS authorId
        FROM comments
        WHERE id = #{commentId}
        """)
    CommentOwner findOwnerById(@Param("commentId") long commentId);

    @Delete("DELETE FROM comments WHERE id = #{commentId}")
    int deleteById(@Param("commentId") long commentId);
}