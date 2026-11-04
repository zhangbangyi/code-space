package com.zby;

import org.dromara.autotable.springboot.EnableAutoTable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * @author wuyanzhu
 */
@EnableAutoTable
@SpringBootApplication(scanBasePackages = "com.zby")
@EnableAspectJAutoProxy(exposeProxy = true)

public class WebApplication {
    public static void main(String[] args) {
        SpringApplication.run(WebApplication.class, args);
    }
}
