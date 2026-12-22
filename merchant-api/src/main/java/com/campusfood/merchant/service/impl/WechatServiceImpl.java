package com.campusfood.merchant.service.impl;

import com.campusfood.domain.WechatCredentials;
import com.campusfood.domain.WechatIdentity;
import com.campusfood.merchant.mapper.WechatConfigMapper;
import com.campusfood.merchant.service.IWechatService;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Service
public class WechatServiceImpl implements IWechatService {
    private final WechatConfigMapper configMapper;
    private final String keyFile;
    private final RestClient client;
    private final ObjectMapper json;

    public WechatServiceImpl(WechatConfigMapper configMapper, ObjectMapper json,
            @Value("${app.wechat-master-key-file}") String keyFile) {
        this.configMapper = configMapper;
        this.json = json;
        this.keyFile = keyFile;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.client = RestClient.builder().requestFactory(factory).baseUrl("https://api.weixin.qq.com").build();
    }

    @Override
    public WechatIdentity exchange(String code) {
        var credentials = credentials();
        Map<?, ?> result;
        try {
            String body = client.get().uri(builder -> builder.path("/sns/jscode2session")
                    .queryParam("appid", "{appId}").queryParam("secret", "{secret}")
                    .queryParam("js_code", "{code}").queryParam("grant_type", "authorization_code")
                    .build(credentials.appId(), credentials.appSecret(), code)).retrieve().body(String.class);
            // 微信也会以 text/plain 返回 JSON，先读取正文再解析。
            result = body == null ? null : json.readValue(body, Map.class);
        } catch (Exception ignored) {
            // HTTP 异常可能含完整查询地址，避免将 AppSecret 写入日志或响应。
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "微信登录暂不可用，请稍后重试");
        }
        if (result != null && result.get("openid") instanceof String openId
                && openId.matches("[A-Za-z0-9_-]{1,128}")) {
            return new WechatIdentity(credentials.appId(), openId);
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "微信登录凭证失效，请重新登录");
    }

    private WechatCredentials credentials() {
        try {
            return WechatCredentials.fromRow(configMapper.findLatestConfig(), keyFile);
        } catch (IllegalArgumentException invalidConfig) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "管理员后台的小程序微信配置不可用");
        }
    }
}
