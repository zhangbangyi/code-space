package com.zby.web;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.zby.WebApplication;
import com.zby.common.utils.JwtUtils;
import com.zby.mapper.ArticleMapper;
import com.zby.model.enums.StatusEnum;
import com.zby.model.mongotest;
import com.zby.model.pojo.Article;
import io.jsonwebtoken.Claims;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.DataType;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Set;

@SpringBootTest(classes = WebApplication.class)
class WebApplicationTests {
    @Autowired
    private ArticleMapper articleMapper;
    @Autowired
    private MongoClient mongoClient;
    @Autowired
    private RedisTemplate redisTemplate;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private JwtUtils jwtUtils;

    @Test
    void contextLoads() {
        Article a = new Article();
        a.setTitle("123");
        a.setContent("123");
        // a.setSummary("123");
        // a.setCoverImage("123");
        a.setUserId(123);
        a.setCategoryId(123);
        a.setStatus(StatusEnum.ARTICLE_STATUS_ENUM);
        a.setViewCount(123);
        // a.setId(123);
        // a.setCreatedAt(LocalDateTime.now());
        // a.setUpdatedAt(LocalDateTime.now());
        // a.setDeleted(false);
        articleMapper.insert(a);
    }

    @Test
    void testMongo() {
        MongoDatabase database = mongoClient.getDatabase("zhangyi");
        System.out.println("link successful");
        database.createCollection("testData");
    }

    @Test
    void testMongo2() {
        MongoDatabase database = mongoClient.getDatabase("zhangyi");
        System.out.println("link successful");
        MongoCollection<Document> testData = database.getCollection("testData");
        testData.insertOne(new Document("name", "56test").append("age", 56));


    }

    @Test
    void testMongo3() {
        mongotest mongotest = new mongotest();
        mongotest.setName("57test");
        mongotest.setAge("57");
        MongoDatabase database = mongoClient.getDatabase("zhangyi");
        database.getCollection("testData")
                .insertOne(new Document("name", mongotest.getName()).append("age", mongotest.getAge()));


    }

    @Test
    void testMongo4() {
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJrZXkiOiI4YjFhMGI2OS04MDBkLTQyNGItYTk0Mi0yMTQzYTA1ZDk3NTkiLCJpZCI6IjIiLCJleHAiOjE3NDc1NDU3NjF9.EqcYiX2RjeB6RapoD1djc6nuD2J7XlTxC_37SfM4Kpg";
        Claims parseToken = jwtUtils.parseToken(token);
        System.out.println(parseToken.get("id"));

    }

    @Test
    void testRedis() {
        RedisConnectionFactory connectionFactory = redisTemplate.getConnectionFactory();
        String ping = connectionFactory.getConnection().ping();
        System.out.println(ping);
    }

    /**
     * 增删改查
     */
    @Test
    void testRedis2() {
//        redisTemplate.rename("k5", "k6");
//         Long add = redisTemplate.opsForSet().add("k7", "v7");
//         获取k7的值
//          Set<Object> k7 = redisTemplate.opsForSet().members("k7");
//         Long add = stringRedisTemplate.opsForSet().add("k7", "v7");
        String[] members = {"v6", "v8", "v9"};
        Long add = stringRedisTemplate.opsForSet().add("k7", members);
        System.out.println(add);

    }

    @Test
    void testRedis3() {
//          Boolean k7 = redisTemplate.hasKey("k5");

//          Set<String> s = stringRedisTemplate.opsForSet().members("k7");
        Boolean k8 = redisTemplate.delete("k7");
        System.out.println(k8);
    }

    @Test
    void testRedis4() {
        DataType type = stringRedisTemplate.type("k7");
        System.out.println("k5 的数据类型: " + type);
    }

    @Test
    void testDelectRedis5() {
        Boolean k7 = redisTemplate.delete("k7");
        System.out.println(k7);

    }

    @Test
    void testRedis6() {
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJrZXkiOiJmMGEwZWE3MS1jZGRjLTQ5OWItYTQzYy00OTA1NmRmNDc1ZWQiLCJpZCI6IjIiLCJleHAiOjE3NjIwMDE3NDV9.I_Z0-2gJCnZ8j0ii_DB9Xj3giIKMKHfarMWxw-0mxws";

        JwtUtils jwtUtils1 = new JwtUtils();
        Claims claims = jwtUtils1.expiredToken(token);
        System.out.println(claims.get("id"));
//        System.out.println();
    }


}
