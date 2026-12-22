package com.campusfood.merchant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.campusfood.merchant.mapper.WechatConfigMapper;
import com.campusfood.merchant.service.impl.WechatServiceImpl;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

class WechatLoginTest {
    @Test
    void reloadsCredentialsAndKeepsEachOpenIdWithItsOriginalApp(@TempDir Path temp) throws Exception {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        Path file = temp.resolve("key");
        Files.writeString(file, Base64.getEncoder().encodeToString(key));
        var mapper = mock(WechatConfigMapper.class);
        String first = "wx1111111111111111";
        String second = "wx2222222222222222";
        when(mapper.findLatestConfig()).thenReturn(row(key, first, "one"))
                .thenReturn(row(key, second, "two")).thenReturn(null);
        var service = new WechatServiceImpl(mapper, JsonMapper.builder().build(), file.toString());
        var builder = RestClient.builder().baseUrl("https://api.weixin.qq.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(service, "client", builder.build());
        server.expect(queryParam("appid", first)).andExpect(queryParam("secret", "one"))
                .andRespond(withSuccess("{\"openid\":\"first-id\"}", MediaType.TEXT_PLAIN));
        server.expect(queryParam("appid", second)).andExpect(queryParam("secret", "two"))
                .andRespond(withSuccess("{\"openid\":\"second-id\"}", MediaType.APPLICATION_JSON));

        var before = service.exchange("code1");
        var after = service.exchange("code2");
        assertEquals(first, before.appId());
        assertEquals("first-id", before.openId());
        assertEquals(second, after.appId());
        assertEquals("second-id", after.openId());
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> service.exchange("code3")).getStatusCode().value());
        server.verify();
    }

    private Map<String, Object> row(byte[] key, String appId, String secret) throws Exception {
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        cipher.updateAAD("user_appsecret".getBytes(StandardCharsets.UTF_8));
        return Map.of("user_app_id", appId, "purpose", "user_appsecret", "nonce", nonce,
                "ciphertext", cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8)));
    }
}
