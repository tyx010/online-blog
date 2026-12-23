package blog;

import blog.auth.*;
import blog.common.GlobalExceptionHandler;
import blog.controller.*;
import blog.dao.*;
import blog.model.*;
import blog.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BlogTest {
    private final UserDao users = mock(UserDao.class);
    private final JwtService jwt = new JwtService(UUID.randomUUID().toString());
    private final RequestAuth auth = new RequestAuth(jwt, users);

    @Test void adminRoutesCheckCurrentRole() throws Exception {
        ArticleService articles = mock(ArticleService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new ArticleController(articles))
                .addMappedInterceptors(new String[]{"/api/admin/**"}, new AdminInterceptor(auth))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String path = "/api/admin/articles/2";
        mvc.perform(delete(path)).andExpect(status().isUnauthorized());
        mvc.perform(delete(path).header("Authorization","Bearer invalid")).andExpect(status().isUnauthorized());
        String token = "Bearer " + jwt.issue(5);
        when(users.findRoleById(5)).thenReturn("USER","ADMIN");
        mvc.perform(delete(path).header("Authorization",token)).andExpect(status().isForbidden());
        verifyNoInteractions(articles);
        mvc.perform(delete(path).header("Authorization",token)).andExpect(status().isOk());
        verify(articles).deleteArticle(2);
        mvc.perform(get("/api/articles/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test void onlyOwnerOrAdminMayDeleteComment() {
        CommentDao dao = mock(CommentDao.class);
        var service = new CommentService(mock(ArticleService.class), dao);
        when(dao.findOwnerById(10)).thenReturn(new CommentOwner(10, 2L));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.deleteComment(10, 5, "USER"));
        assertEquals(403, error.getStatusCode().value());
        verify(dao, never()).deleteById(10);
        when(dao.deleteById(10)).thenReturn(1);
        service.deleteComment(10, 2, "USER");
        service.deleteComment(10, 1, "ADMIN");
        verify(dao, times(2)).deleteById(10);
    }

    @Test void registrationAndLogin() {
        var service = new UserService(users, jwt);
        String password = UUID.randomUUID().toString();
        service.register(new RegisterRequest("reader",password));
        var hash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(users).insert(eq("reader"),hash.capture());
        assertNotEquals(password,hash.getValue());
        when(users.findByUsername("reader")).thenReturn(new UserAccount(2,"reader",hash.getValue(),"USER"));
        assertEquals(2,jwt.verifyAndGetUserId(service.login(new LoginRequest("reader", password)).token()));
        assertEquals(401,assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("reader","incorrect"))).getStatusCode().value());
    }

    @Test @SuppressWarnings("unchecked")
    void homeCacheAndInvalidation() {
        ArticleDao dao = mock(ArticleDao.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String,String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        String key = "blog:articles:home";
        when(ops.get(key)).thenReturn(null,null,"[]");
        when(dao.findPage(10,0)).thenReturn(List.of());
        var service = new ArticleService(dao,redis,new ObjectMapper());
        service.getArticlePage(1,10);
        service.getArticlePage(1,10);
        verify(dao,times(1)).findPage(10,0);
        verify(ops).set(key,"[]",java.time.Duration.ofMinutes(2));
        service.getArticlePage(2,10);
        verify(dao).findPage(10,10);
        clearInvocations(redis);
        service.createArticle(new CreateArticleRequest(1L," title ","body"));
        var order = inOrder(dao,redis);
        order.verify(dao).insert(new CreateArticleRequest(1L,"title","body"));
        order.verify(redis).delete(key);
    }
}
