package com.zby.common.exception;

import com.zby.common.utils.ResultUtil;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
@Hidden
public class GlobalExceptionHandler {
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ResultUtil<Object> handleAccessDenied(AccessDeniedException exception) {
        return new ResultUtil<>(403, "Access denied", null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResultUtil<Object> handleIllegalArgument(IllegalArgumentException exception) {
        return ResultUtil.fail(exception.getMessage());
    }

    /**
     * 处理上传内容超过 spring.servlet.multipart.max-file-size / max-request-size 的异常。
     * <p>
     * 该异常由 Servlet 容器在进入 Controller 之前抛出，业务代码无法捕获，
     * 因此必须在此兜底；否则客户端只会收到英文的 “Maximum upload size exceeded”，
     * 而日志里也只留下这一行没有任何堆栈的错误。
     *
     * @param exception 上传超限异常
     * @return 提示图片大小限制的失败响应
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ResultUtil<Object> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException exception) {
        log.warn("Upload rejected: multipart size limit exceeded (max-file-size={})",
                exception.getMaxUploadSize());
        return ResultUtil.fail("图片大小超出限制：单张图片不能超过 2MB，请压缩后重试。");
    }

    /**
     * 通用异常处理方法（处理所有Throwable及其子类异常）
     * 遍历异常原因链，获取第一个包含本地化消息的异常信息
     *
     * @param e 捕获到的异常对象
     * @return ResultUtil<Object> 包含错误码和错误消息的响应对象
     * 默认错误码为失败状态，消息取自第一个有本地化消息的异常
     */
    @ExceptionHandler(Throwable.class)
    public ResultUtil<Object> getException(Throwable e) {
        ResultUtil<Object> result = ResultUtil.fail();
        Throwable cause = e;
        while (!ObjectUtils.isEmpty(cause)) {
            if (!ObjectUtils.isEmpty(cause.getLocalizedMessage())) {
                // 记录原始异常：以 e 而非 cause 打印，才能保留完整堆栈与 cause 链。
                // 否则“图片上传失败”这类包装异常会掩盖真正的根因（例如 MinIO 连接被拒绝）。
                log.error(cause.getLocalizedMessage(), e);
                result.setMsg(cause.getLocalizedMessage());
                return result;
            }
            cause = cause.getCause();
        }
        log.error("Unhandled exception without message", e);
        return result;
    }

    /**
     * 处理自定义BlogException异常
     *
     * @param e 捕获到的BlogException异常实例
     * @return ResultUtil<Object> 包含特定错误码和消息的响应对象
     * 错误码和消息直接取自异常对象本身
     */
    @ExceptionHandler(BlogException.class)
    public ResultUtil<Object> getBlogException(BlogException e) {
        ResultUtil<Object> result = new ResultUtil<>();
        result.setCode(e.getCode());
        result.setMsg(e.getLocalizedMessage());
        return result;
    }

    @ExceptionHandler(CannotGetJdbcConnectionException.class)
    public ResultUtil<Object> handleJdbcConnectionException(CannotGetJdbcConnectionException e) {
        log.error("Database connection failure", e);
        String message = "数据库连接失败，请检查 SPRING_DATASOURCE_URL、SPRING_DATASOURCE_USERNAME、SPRING_DATASOURCE_PASSWORD。";
        Throwable rootCause = e.getMostSpecificCause();
        if (rootCause != null && rootCause.getMessage() != null) {
            String rootMessage = rootCause.getMessage();
            if (rootMessage.contains("Access denied")) {
                message = "数据库认证失败：当前 MySQL 用户名或密码不正确。请设置正确的 SPRING_DATASOURCE_USERNAME 和 SPRING_DATASOURCE_PASSWORD。";
            } else if (rootMessage.contains("Unknown database")) {
                message = "数据库不存在：请检查 SPRING_DATASOURCE_URL 中配置的库名是否正确。";
            } else if (rootMessage.contains("Communications link failure") || rootMessage.contains("Connection refused")) {
                message = "数据库不可达：请检查 MySQL 服务、主机地址和端口配置。";
            }
        }
        return ResultUtil.fail(message);
    }

    @ExceptionHandler(RateLimitException.class)
    public ResultUtil<Object> handleRateLimit(BlogException e) {
        ResultUtil<Object> result = new ResultUtil<>();
        result.setCode(e.getCode());
        result.setMsg(e.getLocalizedMessage());
        return result;
    }
}
