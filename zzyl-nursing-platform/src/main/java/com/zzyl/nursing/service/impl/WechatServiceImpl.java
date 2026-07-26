package com.zzyl.nursing.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.zzyl.nursing.service.WechatService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class WechatServiceImpl implements WechatService {


    // 登录
    private static final String REQUEST_URL = "https://api.weixin.qq.com/sns/jscode2session?grant_type=authorization_code";

    // 获取token
    private static final String TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential";

    // 获取手机号
    private static final String PHONE_REQUEST_URL = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=";


    @Value("${wechat.appId}")
    private String appid;

    @Value("${wechat.appSecretaceous}")
    private String secret;


    /**
     * 获取openid
     * @param code
     * @return
     */
    @Override
    public String getOpenid(String code) {
        //1，组装微信所需参数
        Map<String, Object> params = getAppConfig();
        params.put("js_code", code);

        //2.请求微信code2Session接口
        String response = HttpUtil.get(REQUEST_URL, params);

        //3.解析微信返回的Json
        JSONObject result = JSONUtil.parseObj(response);

        //4.微信失败时，统一抛出异常
//        Integer errcode = result.getInt("errcode");
//        if (errcode != null && errcode != 0) {
//            throw new RuntimeException(result.getStr("errmsg"));
//        }
        checkWechatError(result);

        //5.成功时返回openid
        return result.getStr("openid");
    }

    @Override
    public String getPhone(String detailCode) {
        // 1. 先获取微信全局 access_token
        String accessToken = getAccessToken();

        // 2. 用手机号凭证换取手机号；微信接口要求 JSON 请求体
        Map<String, Object> params = new HashMap<>();
        params.put("code", detailCode);

        String response = HttpRequest
                .post(PHONE_REQUEST_URL + accessToken)
                .body(JSONUtil.toJsonStr(params), ContentType.JSON.getValue())
                .execute()
                .body();

        // 3. 解析并处理微信业务错误
        JSONObject result = JSONUtil.parseObj(response);
        checkWechatError(result);

        // 4. 从 phone_info 中取出完整手机号
        JSONObject phoneInfo = result.getJSONObject("phone_info");
        if (phoneInfo == null) {
            throw new RuntimeException("微信未返回手机号");
        }
        return phoneInfo.getStr("phoneNumber");
    }
    /**
     * 封装公共参数
     * @return
     */
    private Map<String,Object> getAppConfig() {
        Map<String,Object> params = new HashMap<>();
        params.put("appid",appid);
        params.put("secret",secret);
        return params;
    }

    private String getAccessToken() {
        String response = HttpUtil.get(TOKEN_URL, getAppConfig());
        JSONObject result = JSONUtil.parseObj(response);
        checkWechatError(result);

        String accessToken = result.getStr("access_token");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("微信未返回 access_token");
        }
        return accessToken;
    }

    private void checkWechatError(JSONObject result) {
        Integer errcode = result.getInt("errcode");
        if (errcode != null && errcode != 0) {
            throw new RuntimeException(result.getStr("errmsg"));
        }
    }
}