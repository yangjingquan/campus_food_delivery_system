package com.campusfood.rider.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.campusfood.rider.mapper.WechatConfigurationMapper;
import com.campusfood.rider.service.impl.WechatServiceImpl;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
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
import tools.jackson.databind.json.JsonMapper;

class WechatReminderTest {
    @Test
    void refreshesTokenOnSecretRotationAndRejectsCrossAppRecipients(@TempDir Path temp) throws Exception {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        Path file = temp.resolve("key");
        Files.writeString(file, Base64.getEncoder().encodeToString(key));
        var mapper = mock(WechatConfigurationMapper.class);
        String first = "wx1111111111111111";
        String second = "wx2222222222222222";
        when(mapper.findLatestUserConfig()).thenReturn(List.of(row(key, first, "one")))
                .thenReturn(List.of(row(key, first, "two")))
                .thenReturn(List.of(row(key, second, "three")));
        var service = new WechatServiceImpl(mapper, JsonMapper.builder().build(), file.toString());
        var builder = RestClient.builder().baseUrl("https://api.weixin.qq.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(service, "client", builder.build());
        for (String token : List.of("original", "rotated")) {
            server.expect(requestTo("https://api.weixin.qq.com/cgi-bin/stable_token"))
                    .andRespond(withSuccess("{\"access_token\":\"" + token + "\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
            server.expect(requestTo("https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token=" + token))
                    .andRespond(withSuccess("{\"errcode\":0}", MediaType.APPLICATION_JSON));
        }

        assertEquals(0, service.sendReminder(first, "old-user", "template", Map.of()));
        assertEquals(0, service.sendReminder(first, "old-user", "template", Map.of()));
        assertEquals(-1, service.sendReminder(first, "old-user", "template", Map.of()));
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
