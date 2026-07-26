package com.zzyl.nursing.test;

import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import cn.hutool.json.JSONUtil;
import nonapi.io.github.classgraph.json.JSONUtils;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class HttpTest {

    @Test
    public void testGet() {
        String result = HttpUtil.get("https://www.baidu.com");
        System.out.println(result);
    }

    @Test
    public void testCreateRequest() {
        // 构建查询参数
        Map<String,Object> paramMap = new HashMap<>();
        paramMap.put("pageNum", 1);
        paramMap.put("pageSize", 5);
        // 分页查询护理项目
        HttpResponse response = HttpUtil.createRequest(Method.GET, "http://localhost:8080/nursing/project/list")
                .header("Authorization",
                        "Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsImxvZ2luX3VzZXJfa2V5IjoiMjI3ZDZiMzctNmU5ZS00MjQ5LTlhYjktYmEzYzAzMzdjMTk1In0.gLauap2oce4EdEk4c3oJGmvX-_Nanhc38l8ZT4pRM5QmN8AIYVWjH9hTCS7TN__zyLXMZePvoeVJkE5yVx0cGg")
                .form(paramMap)
                .execute();
        if(response.isOk()){
            System.out.println(response.body());
        }
    }


    @Test
    public void testCreatePost() {
        String url = "http://localhost:8080/nursing/project";
        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("name", "护理项目测试");
        paramMap.put("orderNo", 1);
        paramMap.put("unit", "次");
        paramMap.put("price", 10.00);
        paramMap.put("image", "https://yjy-slwl-oss.oss-cn-hangzhou.aliyuncs.com/ae7cf766-fb7b-49ff-a73c-c86c25f280e1.png");
        paramMap.put("nursingRequirement", "无特殊要求");
        paramMap.put("status", 1);

        HttpResponse response = HttpUtil.createPost(url).body(JSONUtil.toJsonStr(paramMap))
                .header("Authorization",
                        "Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsImxvZ2luX3VzZXJfa2V5IjoiMjI3ZDZiMzctNmU5ZS00MjQ5LTlhYjktYmEzYzAzMzdjMTk1In0.gLauap2oce4EdEk4c3oJGmvX-_Nanhc38l8ZT4pRM5QmN8AIYVWjH9hTCS7TN__zyLXMZePvoeVJkE5yVx0cGg")
                .execute();

        if(response.isOk()){
            System.out.println(response.body());
        }
    }

}