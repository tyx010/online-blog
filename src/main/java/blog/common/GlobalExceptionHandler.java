package blog.common;

import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {
        Result<Void> body = new Result<>(
                400, "参数 " + exception.getName() + " 格式错误", null
        );
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Result<Void>> handleStatusException(
            ResponseStatusException exception) {
        int code = exception.getStatusCode().value();
        Result<Void> body = new Result<>(code, exception.getReason(), null);

        return ResponseEntity.status(exception.getStatusCode()).body(body);
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> handleDataIntegrityViolation() {
        HttpStatus status = HttpStatus.CONFLICT;
        Result<Void> body = new Result<>(
                status.value(),
                "操作与现有数据冲突，请检查关联记录或重复数据",
                null
        );
        return ResponseEntity.status(status).body(body);
    }
}