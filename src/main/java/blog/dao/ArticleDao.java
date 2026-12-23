package blog.dao;
import blog.model.CreateArticleRequest;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import blog.model.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import blog.model.ArticleSummary;

@Mapper
public interface ArticleDao {

    @Select("SELECT id, title, content FROM articles WHERE id = #{id}")
    Article findById(@Param("id") long id);

    @Select("""
    SELECT id, title, content
    FROM articles
    WHERE category_id = #{categoryId}
    ORDER BY id DESC
    """)
    List<Article> findByCategoryId(@Param("categoryId") long categoryId);

    @Insert("""
    INSERT INTO articles (category_id, title, content)
    VALUES (#{categoryId}, #{title}, #{content})
    """)
    void insert(CreateArticleRequest request);
    @Update("""
        UPDATE articles
        SET category_id = #{request.categoryId},
            title = #{request.title},
            content = #{request.content}
        WHERE id = #{id}
        """)
    int updateById(
            @Param("id") long id,
            @Param("request") CreateArticleRequest request
    );
    @Delete("DELETE FROM articles WHERE id = #{id}")
    int deleteById(@Param("id") long id);
    @Select("""
        SELECT id, title, category_id AS categoryId
        FROM articles
        ORDER BY id DESC
        LIMIT #{size} OFFSET #{offset}
        """)
    List<ArticleSummary> findPage(
            @Param("size") int size,
            @Param("offset") long offset
    );

}