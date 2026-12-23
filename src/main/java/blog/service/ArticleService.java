package blog.service;

import blog.dao.ArticleDao;
import blog.model.Article;
import blog.model.CreateArticleRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import blog.model.ArticleSummary;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
@Service
public class ArticleService {

   private static final String HOME_CACHE_KEY = "blog:articles:home";
   private boolean homeCacheNeedsInvalidation = true;

    private final ArticleDao articleDao;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public ArticleService(
            ArticleDao articleDao,
            StringRedisTemplate redis,
            ObjectMapper objectMapper
    ) {
        this.articleDao = articleDao;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }
    public List<Article> getArticlesByCategory(long categoryId) {
        return articleDao.findByCategoryId(categoryId);
    }

    public Article getArticle(long id) {

        Article article = articleDao.findById(id);
        if (article == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private CreateArticleRequest validateAndNormalize(CreateArticleRequest request) {
        if (request.categoryId() == null || request.categoryId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择分类");
        }
        if (request.title() == null || request.title().isBlank()
                || request.title().strip().length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "标题不能为空，且最多 160 个字符");
        }
        if (request.content() == null || request.content().isBlank()
                || request.content().length() > 15000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "正文不能为空，且最多 15000 个字符");
        }

        return new CreateArticleRequest(
            request.categoryId(),
            request.title().strip(),
            request.content()
        );
    }
    // 首页命中可并发读取，重建缓存和修改文章共用写锁。
    private final ReentrantReadWriteLock cacheLock = new ReentrantReadWriteLock();
    private final Lock readLock = cacheLock.readLock();
    private final Lock writeLock = cacheLock.writeLock();

    public void createArticle(CreateArticleRequest request) {
        CreateArticleRequest normalized = validateAndNormalize(request);
        writeLock.lock();
        try {
            articleDao.insert(normalized);
            invalidateHomeCache();
        } finally {
            writeLock.unlock();
        }
    }

    public void updateArticle(long id, CreateArticleRequest request) {
        CreateArticleRequest normalized = validateAndNormalize(request);
        writeLock.lock();
        try {
            if (articleDao.updateById(id, normalized) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文章不存在");
            }
            invalidateHomeCache();
        } finally {
            writeLock.unlock();
        }
    }

    public void deleteArticle(long id) {
        writeLock.lock();
        try {
            if (articleDao.deleteById(id) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文章不存在");
            }
            invalidateHomeCache();
        } finally {
            writeLock.unlock();
        }
    }

    public List<ArticleSummary> getArticlePage(int page, int size) {
        if (page < 1 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "页码至少为 1，每页条数必须在 1 到 50 之间");
        }
        long offset = (page - 1L) * size;
        if (page != 1 || size != 10) {
            return articleDao.findPage(size, offset);
        }

        readLock.lock();
        try {
            if (!homeCacheNeedsInvalidation) {
                List<ArticleSummary> cached = readHomeCache();
                if (cached != null) return cached;
            }
        } finally {
            readLock.unlock();
        }

        // 先释放读锁，再申请写锁。等待期间别的线程可能已经建好缓存。
        writeLock.lock();
        try {
            if (homeCacheNeedsInvalidation && !invalidateHomeCache()) {
                return articleDao.findPage(size, offset);
            }
            List<ArticleSummary> cached = readHomeCache();
            if (cached != null) return cached;

            List<ArticleSummary> articles = articleDao.findPage(size, offset);
            try {
                String json = objectMapper.writeValueAsString(articles);
                redis.opsForValue().set(HOME_CACHE_KEY, json, Duration.ofMinutes(2));
            } catch (DataAccessException | JsonProcessingException exception) {
                // 本次查询成功，缓存写入失败也返回数据库结果。
            }
            return articles;
        } finally {
            writeLock.unlock();
        }
    }

    private List<ArticleSummary> readHomeCache() {
        try {
            String cached = redis.opsForValue().get(HOME_CACHE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<List<ArticleSummary>>() {});
            }
        } catch (DataAccessException | JsonProcessingException exception) {
            // 读取失败或 JSON 损坏时按未命中处理。
        }
        return null;
    }

    private boolean invalidateHomeCache() {
        try {
            redis.delete(HOME_CACHE_KEY);
            homeCacheNeedsInvalidation = false;
            return true;
        } catch (DataAccessException exception) {
            homeCacheNeedsInvalidation = true;
            return false;
        }
    }
}