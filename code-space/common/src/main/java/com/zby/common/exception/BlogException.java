package com.zby.common.exception;

import com.zby.common.utils.ResultEnum;
import lombok.Getter;

// 创建一个异常类
@Getter
public class BlogException extends RuntimeException {
    private final int code;

    public BlogException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BlogException(ResultEnum resultEnum) {
        super(resultEnum.getMsg());
        this.code = resultEnum.getCode();
    }

}
