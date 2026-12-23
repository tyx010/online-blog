package blog.service;

import blog.dao.CategoryDao;
import blog.model.Category;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<Category> getCategories() {
        return categoryDao.findAll();
    }

   public void createCategory(String name) {
        categoryDao.insert(normalizeName(name));
    }

    public void updateCategory(long id, String name) {
        String cleanName = normalizeName(name);
        int updatedRows = categoryDao.updateById(id, cleanName);

        if (updatedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "分类不存在");
        }
    }

    public void deleteCategory(long id) {
        int deletedRows = categoryDao.deleteById(id);

        if (deletedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "分类不存在");
        }
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "分类名称不能为空");
        }

        String cleanName = name.strip();
        if (cleanName.length() > 60) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "分类名称最多 60 个字符");
        }

        return cleanName;
    }
}