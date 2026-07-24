package com.zzyl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@SpringBootTest
public class RedisTest {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Test
    public void test() {

        System.out.println(redisTemplate);
    }
    @Test
    public void testString() {
        //普通的set方法
        redisTemplate.opsForValue().set("name", "张三");
        System.out.println(redisTemplate.opsForValue().get("name"));

        //带有过期时间
        redisTemplate.opsForValue().set("token","121272378173",20, TimeUnit.SECONDS);
        System.out.println(redisTemplate.opsForValue().get("token"));

        //setNx
        redisTemplate.opsForValue().setIfAbsent("lock","abc123");
        redisTemplate.opsForValue().setIfAbsent("lock","uwr7837");

    }

    @Test
    public void testHash() {
        //hash
        redisTemplate.opsForHash().put("user","name","李四");
        redisTemplate.opsForHash().put("user","age","20");

        //根据大key和小key获取值
        Object o = redisTemplate.opsForHash().get("user", "name");
        System.out.println(o);

        //根据大key获取所有值
        Set<Object> user = redisTemplate.opsForHash().keys("user");
        System.out.println(user);

        //删除小key和值
        redisTemplate.opsForHash().delete("user", "name");

    }
    @Test
    public void testZset() {
        redisTemplate.opsForZSet().add("myZset","a",1);
        redisTemplate.opsForZSet().add("myZset","b",10);
        redisTemplate.opsForZSet().add("myZset","c",100);

        System.out.println(redisTemplate.opsForZSet().range("myZset", 0, -1));

        redisTemplate.opsForZSet().incrementScore("myZset","a",10);
        System.out.println(redisTemplate.opsForZSet().range("myZset", 0, -1));

        redisTemplate.opsForZSet().remove("myZset", "b");
    }
}