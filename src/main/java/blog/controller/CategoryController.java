package blog.controller;

import blog.common.Result;
import blog.model.Category;
import blog.model.CreateCategoryRequest;
import blog.service.CategoryService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
@RestController
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    public Result<List<Category>> getCategories() {
        return Result.ok(categoryService.getCategories());
    }

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Void> createCategory(@RequestBody CreateCategoryRequest request) {
        categoryService.createCategory(request.name());
        return Result.ok(null);
    }

    @PutMapping("/api/admin/categories/{id}")
    public Result<Void> updateCategory(
            @PathVariable("id") long id,
            @RequestBody CreateCategoryRequest request
    ) {
        categoryService.updateCategory(id, request.name());
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable("id") long id) {
        categoryService.deleteCategory(id);
        return Result.ok(null);
    }
}