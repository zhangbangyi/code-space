package com.zby.web;

import com.zby.common.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import org.springframework.core.io.UrlResource;

public class Test {
    public static void loadAndReadUrlResource(String path) {
        // 创建一个 Resource 对象
        UrlResource url = null;
        try {
            url = new UrlResource(path);
            // 获取资源名
            System.out.println(url.getFilename());
            System.out.println(url.getURI());
            // 获取资源描述
            System.out.println(url.getDescription());
            //获取资源内容
            System.out.println(url.getInputStream().read());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String[] args) {
//            // 原始 URL
//            String token ="eyJhbGciOiJIUzI1NiJ9.eyJrZXkiOiJmMGEwZWE3MS1jZGRjLTQ5OWItYTQzYy00OTA1NmRmNDc1ZWQiLCJpZCI6IjIiLCJleHAiOjE3NjIwMDE3NDV9.I_Z0-2gJCnZ8j0ii_DB9Xj3giIKMKHfarMWxw-0mxws";
//
//            JwtUtils jwtUtils1 = new JwtUtils();
//            Claims claims = jwtUtils1.expiredToken(token);
//            System.out.println(claims.get("id"));
//            loadAndReadUrlResource("https://www.baidu.com");
        loadAndReadUrlResource("file:src/main/resources/UrlResource.txt");
    }
}

