package blog.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import blog.common.Result;
import blog.model.Article;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/api/hello")
    public Result<String> greet() {
        return Result.ok("Hello, Blog!");
    }

    @GetMapping("/api/demo/missing-article")
    public Result<String> missingArticle() {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文章不存在");
    }

    
}