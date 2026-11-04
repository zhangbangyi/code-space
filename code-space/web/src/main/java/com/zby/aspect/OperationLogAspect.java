package com.zby.aspect;

import com.alibaba.fastjson2.JSON;
import com.zby.model.pojo.OperationLog;

import com.zby.service.OperationLogService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


@Aspect
@Component
@Slf4j
public class OperationLogAspect {
    //注入Service用于把日志保存数据库
    @Resource
    private OperationLogService operationLogService;


    @Around(value = "@annotation(operationLog)")
    public Object doAround(ProceedingJoinPoint joinPoint, com.zby.common.annotation.OperationLog operationLog) throws Throwable {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        // 获取开始时间
        long startTime = System.currentTimeMillis();

        // 基础信息获取
        OperationLog saveOperationLog = new OperationLog();
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        saveOperationLog.setUri(request.getRequestURI());
        saveOperationLog.setIp(request.getRemoteAddr());
        saveOperationLog.setOperation(operationLog.value());
        saveOperationLog.setBusinessType(operationLog.businessType());
        saveOperationLog.setRequestMethod(request.getMethod());

        if (principal != null) {
            saveOperationLog.setOperator(principal.toString());
        } else {
            saveOperationLog.setOperator("匿名用户");
        }
        // 3. 记录请求参数（脱敏）
        if (!"GET".equals(request.getMethod())) {
            saveOperationLog.setParams(maskSensitiveData(joinPoint.getArgs()));
        }
        // 获取结束时间
        Object result = null;
        try {
            result = joinPoint.proceed();
            saveOperationLog.setStatus(0);

        } catch (Exception e) {
            saveOperationLog.setStatus(1);
            saveOperationLog.setErrorMsg(e.getMessage());
            throw e;
        } finally {
            saveOperationLog.setCostTime(System.currentTimeMillis() - startTime);
            extracted(saveOperationLog);
        }

        return result;
    }

    @Async
    protected void extracted(OperationLog saveOperationLog) {
        operationLogService.save(saveOperationLog);
    }

    // 脱敏
    private String maskSensitiveData(Object[] args) {
        try {
            String json = JSON.toJSONString(args);
            // 脱敏：替换 password、email 等字段
            return json.replaceAll("(\"password\"\\s*:\\s*\")[^\"]+\"", "$1******\"")
                    .replaceAll("(\"email\"\\s*:\\s*\")[^\"]+\"", "$1******@***.com\"");
        } catch (Exception e) {
            return "解析失败";
        }
    }


}
