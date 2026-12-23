package blog.controller;

import blog.common.Result;
import blog.model.RegisterRequest;
import blog.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import blog.model.LoginRequest;
import blog.model.LoginResponse;

@RestController
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Void> register(@RequestBody RegisterRequest request) {
        userService.register(request);
        return Result.ok(null);
    }
    @PostMapping("/api/auth/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.ok(userService.login(request));
    }
}