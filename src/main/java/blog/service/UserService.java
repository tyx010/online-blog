package blog.service;

import blog.dao.UserDao;
import blog.model.RegisterRequest;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import blog.model.LoginRequest;
import blog.model.LoginResponse;
import blog.model.UserAccount;
import blog.auth.JwtService;

@Service
public class UserService {

    private final UserDao userDao;
    private final JwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserDao userDao, JwtService jwtService) {
        this.userDao = userDao;
        this.jwtService = jwtService;
    }

    public void register(RegisterRequest request) {
        String username = request.username();
        String password = request.password();

        if (username == null || !username.matches("[A-Za-z0-9_]{3,32}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "用户名须为 3 到 32 位字母、数字或下划线");
        }

        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "密码至少 8 个字符，且最多 72 个 UTF-8 字节");
        }

        String passwordHash = passwordEncoder.encode(password);
        userDao.insert(username, passwordHash);
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.username();
        String password = request.password();

        if (username == null || username.isBlank()
                || password == null || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "请输入有效的用户名和密码");
        }

        UserAccount user = userDao.findByUsername(username);
        if (user == null || !passwordEncoder.matches(password, user.passwordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }

        String token = jwtService.issue(user.id());
        return new LoginResponse(user.id(), user.username(), user.role(), token);
    }
}