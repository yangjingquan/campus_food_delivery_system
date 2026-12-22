package com.campusfood.user.service;

import com.campusfood.domain.WechatCredentials;
import com.campusfood.user.service.impl.WechatIdentityServiceImpl;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

class WechatIdentityServiceTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer wechat = MockRestServiceServer.bindTo(builder).build();
    private final IWechatConfigurationService configuration = mock(IWechatConfigurationService.class);
    private final IWechatIdentityService identity =
        new WechatIdentityServiceImpl(configuration, JsonMapper.builder().build(), builder.build());

    @Test
    void acceptsOpenIdFromPlainTextJson() {
        respondWithPlainText("{\"openid\":\"test-openid\",\"session_key\":\"unused\"}");

        var result = identity.exchangeCode("test-code");
        assertEquals("wx1111111111111111", result.appId());
        assertEquals("test-openid", result.openId());
        wechat.verify();
    }

    @Test
    void rejectsInvalidCodeFromPlainTextJson() {
        respondWithPlainText("{\"errcode\":40029,\"errmsg\":\"invalid code\"}");

        var error = assertThrows(ResponseStatusException.class, () -> identity.exchangeCode("test-code"));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        wechat.verify();
    }

    private void respondWithPlainText(String body) {
        when(configuration.credentials()).thenReturn(
            new WechatCredentials("wx1111111111111111", "test-secret"));
        wechat.expect(requestTo(startsWith("https://api.weixin.qq.com/sns/jscode2session?")))
            .andRespond(withSuccess(body, MediaType.TEXT_PLAIN));
    }
}
