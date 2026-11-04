package com.zby.monitor;

import java.util.*;

import com.zby.common.utils.ResultUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/monitor/cache")
public class CacheController {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 获取 Redis 监控信息（需管理员权限）
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResultUtil getInfo() {
        try {
            // 获取 Redis 基础信息
            Properties info = (Properties) redisTemplate.execute((RedisCallback<Object>) RedisConnection::info);
            // 获取命令统计
            Properties commandStats = (Properties) redisTemplate.execute(
                    (RedisCallback<Object>) connection -> connection.info("commandstats")
            );
            // 获取 DB 大小
            Long dbSize = (Long) redisTemplate.execute(RedisConnection::dbSize);

            Map<String, Object> result = new HashMap<>();
            result.put("info", convertPropertiesToMap(info));
            result.put("dbSize", dbSize);

            // 解析命令统计，用于图表
            List<Map<String, String>> commandList = new ArrayList<>();
            if (commandStats != null) {
                commandStats.stringPropertyNames().forEach(key -> {
                    String value = commandStats.getProperty(key);
                    if (value != null) {
                        String name = StringUtils.removeStart(key, "cmdstat_");
                        String calls = StringUtils.substringBetween(value, "calls=", ",usec");
                        if (calls != null) {
                            Map<String, String> item = new HashMap<>();
                            item.put("name", name);
                            item.put("value", calls);
                            commandList.add(item);
                        }
                    }
                });
            }
            result.put("commandStats", commandList);

            return ResultUtil.success(result);
        } catch (Exception e) {
            return ResultUtil.error("获取 Redis 信息失败: " + e.getMessage());
        }
    }

    // 工具方法：Properties → Map<String, String>
    private Map<String, String> convertPropertiesToMap(Properties props) {
        Map<String, String> map = new HashMap<>();
        for (String key : props.stringPropertyNames()) {
            map.put(key, props.getProperty(key));
        }
        return map;
    }
}
