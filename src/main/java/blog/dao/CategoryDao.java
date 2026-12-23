package blog.dao;

import blog.model.Category;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Update;
@Mapper
public interface CategoryDao {

    @Select("SELECT id, name FROM categories ORDER BY id")
    List<Category> findAll();

    @Insert("INSERT INTO categories (name) VALUES (#{name})")
    void insert(@Param("name") String name);
    
    @Update("UPDATE categories SET name = #{name} WHERE id = #{id}")
    int updateById(@Param("id") long id, @Param("name") String name);

    @Delete("DELETE FROM categories WHERE id = #{id}")
    int deleteById(@Param("id") long id);
}