package com.campusfood.rider.service.impl;

import com.campusfood.domain.WechatCredentials;
import com.campusfood.domain.WechatIdentity;
import com.campusfood.rider.mapper.WechatConfigurationMapper;
import com.campusfood.rider.service.IWechatService;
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
    private final WechatConfigurationMapper configurationMapper;
    private final String keyFile;
    private final RestClient client;
    private final ObjectMapper json;

    public WechatServiceImpl(WechatConfigurationMapper configurationMapper,
                             ObjectMapper json,
                             @Value("${app.wechat-master-key-file}") String keyFile) {
        this.configurationMapper = configurationMapper;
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

    @Override
    public String appId() {
        return credentials().appId();
    }

    private WechatCredentials tokenOwner;
    private String accessToken;
    private long accessTokenExpiresAt;

    private synchronized String accessToken(String appId) {
        var current = credentials();
        // 扫描收件人后若切换了小程序，不能用新应用的令牌给旧 OpenID 发送消息。
        if (!current.appId().equals(appId)) throw new IllegalStateException("小程序已切换");
        long now = System.currentTimeMillis();
        if (current.equals(tokenOwner) && accessToken != null && accessTokenExpiresAt > now) {
            return accessToken;
        }
        try {
            String response = client.post().uri("/cgi-bin/stable_token").body(Map.of(
                "grant_type", "client_credential", "appid", appId, "secret", current.appSecret(), "force_refresh", false
            )).retrieve().body(String.class);
            var result = json.readTree(response);
            String token = result.path("access_token").asText();
            int ttl = result.path("expires_in").asInt();
            if (!token.isBlank() && ttl > 60) {
                tokenOwner = current;
                accessToken = token;
                accessTokenExpiresAt = now + (ttl - 60L) * 1000L;
                return token;
            }
        } catch (RuntimeException ignored) {
            // 微信 HTTP 异常不对外暴露请求参数。
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "微信订阅消息服务暂不可用");
    }

    @Override
    public int sendReminder(String appId, String openid, String templateId, Map<String, Object> fields) {
        try {
            String token = accessToken(appId);
            String response = client.post().uri("/cgi-bin/message/subscribe/send?access_token={token}", token)
                .body(Map.of("touser", openid, "template_id", templateId, "page", "rider/pages/waiting/index",
                    "lang", "zh_CN", "data", fields)).retrieve().body(String.class);
            int code = json.readTree(response).path("errcode").asInt(-1);
            if (code == 40001 || code == 42001) {
                synchronized (this) {
                    accessToken = null;
                }
            }
            return code;
        } catch (RuntimeException exception) {
            return -1;
        }
    }

    private WechatCredentials credentials() {
        try {
            var rows = configurationMapper.findLatestUserConfig();
            return WechatCredentials.fromRow(rows.isEmpty() ? null : rows.getFirst(), keyFile);
        } catch (IllegalArgumentException invalidConfig) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "管理员后台的小程序微信配置不可用");
        }
    }
}
