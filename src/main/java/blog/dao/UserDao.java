package blog.dao;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import blog.model.UserAccount;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserDao {

    @Insert("""
        INSERT INTO users (username, password_hash)
        VALUES (#{username}, #{passwordHash})
        """)
    void insert(@Param("username") String username,
                @Param("passwordHash") String passwordHash);

    @Select("""
        SELECT id, username, password_hash AS passwordHash, role
        FROM users
        WHERE username = #{username}
        """)
    UserAccount findByUsername(@Param("username") String username);
    @Select("SELECT role FROM users WHERE id = #{id}")
    String findRoleById(@Param("id") long id);
}