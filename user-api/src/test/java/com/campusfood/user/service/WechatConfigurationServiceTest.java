package com.campusfood.user.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.campusfood.user.domain.WechatConfig;
import com.campusfood.user.mapper.WechatConfigMapper;
import com.campusfood.user.mapper.WechatConfigurationMapper;
import com.campusfood.user.mapper.WechatSecretMapper;
import com.campusfood.user.service.impl.WechatConfigurationServiceImpl;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class WechatConfigurationServiceTest {
    @TempDir Path temp;

    @Test
    void readsAndDecryptsTheLatestAdminConfigurationOnEveryLogin() throws Exception {
        WechatConfigMapper configMapper = mock(WechatConfigMapper.class);
        WechatSecretMapper secretMapper = mock(WechatSecretMapper.class);
        WechatConfigurationMapper configurationDao = mock(WechatConfigurationMapper.class);
        byte[] key = new byte[32];
        for (int i = 0; i < key.length; i++) key[i] = (byte) i;
        Path keyFile = temp.resolve("master.key");
        Files.writeString(keyFile, Base64.getEncoder().encodeToString(key));
        var first = encrypted(key, "wx1111111111111111", "first-user-secret");
        var second = encrypted(key, "wx2222222222222222", "second-user-secret");
        when(configurationDao.findLatestUserConfig()).thenReturn(List.of(first), List.of(second));
        var latestConfig = new WechatConfig();
        latestConfig.setUserAppId("wx2222222222222222");
        when(configMapper.findLatestAppId()).thenReturn(latestConfig);
        var service = new WechatConfigurationServiceImpl(configMapper, secretMapper, configurationDao,
                keyFile.toString());

        var before = service.credentials();
        var after = service.credentials();
        assertEquals("wx1111111111111111", before.appId());
        assertEquals("first-user-secret", before.appSecret());
        assertEquals("wx2222222222222222", after.appId());
        assertEquals("second-user-secret", after.appSecret());
        assertEquals("wx2222222222222222", service.currentAppId());
        assertFalse(after.toString().contains("second-user-secret"));
    }

    @Test
    void rejectsMissingSecretWrongKeyAndAlteredCiphertext() throws Exception {
        WechatConfigMapper configMapper = mock(WechatConfigMapper.class);
        WechatSecretMapper secretMapper = mock(WechatSecretMapper.class);
        WechatConfigurationMapper configurationDao = mock(WechatConfigurationMapper.class);
        byte[] key = new byte[32];
        Path keyFile = temp.resolve("master.key");
        Files.writeString(keyFile, Base64.getEncoder().encodeToString(key));
        var service = new WechatConfigurationServiceImpl(configMapper, secretMapper, configurationDao,
                keyFile.toString());
        when(configurationDao.findLatestUserConfig()).thenReturn(List.of(Map.of("user_app_id", "")));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(ResponseStatusException.class, service::credentials).getStatusCode());

        byte[] differentKey = new byte[32];
        differentKey[0] = 1;
        var encryptedWithDifferentKey = encrypted(differentKey, "wx1111111111111111", "secret-value");
        when(configurationDao.findLatestUserConfig()).thenReturn(List.of(encryptedWithDifferentKey));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(ResponseStatusException.class, service::credentials).getStatusCode());

        var altered = new HashMap<>(encrypted(key, "wx1111111111111111", "secret-value"));
        ((byte[]) altered.get("ciphertext"))[0] ^= 1;
        when(configurationDao.findLatestUserConfig()).thenReturn(List.of(altered));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(ResponseStatusException.class, service::credentials).getStatusCode());
    }

    @Test
    void noCredentialsOrPaymentFallbackWhenAdminConfigurationIsMissing() {
        var service = new WechatConfigurationServiceImpl(mock(WechatConfigMapper.class),
                mock(WechatSecretMapper.class), mock(WechatConfigurationMapper.class), "");
        assertEquals("", service.currentAppId());
        assertNull(service.currentPaymentVersion());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(ResponseStatusException.class, service::credentials).getStatusCode());
    }

    private static Map<String, Object> encrypted(byte[] key, String appId, String secret) throws Exception {
        byte[] nonce = new byte[12];
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        cipher.updateAAD("user_appsecret".getBytes(StandardCharsets.UTF_8));
        return Map.of("user_app_id", appId, "purpose", "user_appsecret", "nonce", nonce,
                "ciphertext", cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8)),
                "key_fingerprint", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key)));
    }
}
