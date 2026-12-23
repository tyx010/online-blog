package blog.auth;

import blog.dao.UserDao;
import com.auth0.jwt.exceptions.JWTVerificationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class RequestAuth {

    private final JwtService jwtService;
    private final UserDao userDao;

    public RequestAuth(JwtService jwtService, UserDao userDao) {
        this.jwtService = jwtService;
        this.userDao = userDao;
    }

    public record LoggedInUser(long id, String role) {
    }

    public LoggedInUser requireUser(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }

        long userId;
        try {
            String token = authorization.substring("Bearer ".length());
            userId = jwtService.verifyAndGetUserId(token);
        } catch (JWTVerificationException | NumberFormatException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "登录凭证无效或已过期");
        }

        String role = userDao.findRoleById(userId);
        if (role == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "登录用户不存在");
        }

        return new LoggedInUser(userId, role);
    }
}