package blog.auth;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.auth0.jwt.JWTVerifier;

@Service
public class JwtService {

    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    public JwtService(@Value("${blog.jwt.secret}") String secret) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT 密钥至少需要 32 个字节");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm)
        .withIssuer("blog-learning")
        .withClaimPresence("exp")
        .build();
    }

    public String issue(long userId) {
        return JWT.create()
                .withIssuer("blog-learning")
                .withSubject(Long.toString(userId))
                .withExpiresAt(Instant.now().plusSeconds(7200))
                .sign(algorithm);
    }

    public long verifyAndGetUserId(String token) {
        String subject = verifier.verify(token).getSubject();
        return Long.parseLong(subject);
    }
}