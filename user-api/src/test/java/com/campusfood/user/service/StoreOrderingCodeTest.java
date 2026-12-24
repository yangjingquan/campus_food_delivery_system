package com.campusfood.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.campusfood.domain.WechatCredentials;
import com.campusfood.user.mapper.MerchantMapper;
import com.campusfood.user.service.impl.StoreOrderingCodeServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

class StoreOrderingCodeTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer wechat = MockRestServiceServer.bindTo(builder).build();
    private final MerchantMapper merchants = mock(MerchantMapper.class);
    private final IWechatConfigurationService configuration = mock(IWechatConfigurationService.class);
    private final IStoreOrderingCodeService codes = new StoreOrderingCodeServiceImpl(merchants, configuration, JsonMapper.builder().build(), builder.build());

    @Test
    void approvedMerchantsGetDifferentScenesOnTheSameReleasedMenuPage() {
        String first = "12345678901234567890123456789012";
        String second = "M04";
        approve(first);
        approve(second);
        when(configuration.credentials()).thenReturn(new WechatCredentials("wx1111111111111111", "test-secret"));
        wechat.expect(requestTo("https://api.weixin.qq.com/cgi-bin/stable_token"))
                .andExpect(StoreOrderingCodeTest::fixedLengthJson)
                .andRespond(withSuccess("{\"access_token\":\"test-token\",\"expires_in\":7200}", MediaType.TEXT_PLAIN));
        expectImage(first, new byte[] {1, 2});
        expectImage(second, new byte[] {3, 4});

        assertEquals("AQI=", codes.image(first).get("content"));
        assertEquals("AwQ=", codes.image(second).get("content"));
        wechat.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"stable_token", "getwxacodeunlimit"})
    @ExtendWith(OutputCaptureExtension.class)
    void wechatHttpFailureLogsStageAndStatusWithoutSecrets(String stage, CapturedOutput output) {
        approve("M04");
        when(configuration.credentials()).thenReturn(new WechatCredentials("wx1111111111111111", "test-secret"));
        var request = wechat.expect(requestTo("https://api.weixin.qq.com/cgi-bin/stable_token"));
        if (stage.equals("getwxacodeunlimit")) {
            request.andRespond(withSuccess("{\"access_token\":\"test-token\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
            request = wechat.expect(requestTo("https://api.weixin.qq.com/wxa/getwxacodeunlimit?access_token=test-token"));
        }
        request.andRespond(withStatus(HttpStatus.PRECONDITION_FAILED).body("test-secret"));

        var failure = assertThrows(ResponseStatusException.class, () -> codes.image("M04"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, failure.getStatusCode());
        assertTrue(output.getAll().contains(stage + " HTTP 412"));
        for (String sensitive : new String[]{"test-token", "test-secret"}) {
            assertFalse(output.getAll().contains(sensitive));
            assertFalse(failure.getReason().contains(sensitive));
        }
        wechat.verify();
    }

    private static void fixedLengthJson(ClientHttpRequest request) {
        var bytes = ((MockClientHttpRequest) request).getBodyAsBytes();
        assertTrue(bytes.length > 0);
        assertEquals(bytes.length, request.getHeaders().getContentLength());
        assertFalse(request.getHeaders().containsHeader(HttpHeaders.TRANSFER_ENCODING));
        assertEquals(MediaType.APPLICATION_JSON, request.getHeaders().getContentType());
    }

    @Test
    void unapprovedMerchantDoesNotCallWechat() {
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> codes.image("M05")).getStatusCode());
        wechat.verify();
    }

    private void approve(String merchant) {
        when(merchants.existsApproved(merchant)).thenReturn(true);
    }

    private void expectImage(String scene, byte[] image) {
        wechat.expect(requestTo("https://api.weixin.qq.com/wxa/getwxacodeunlimit?access_token=test-token"))
                .andExpect(StoreOrderingCodeTest::fixedLengthJson)
                .andExpect(content().json("""
                    {"scene":"%s","page":"pages/store/index","env_version":"release","check_path":true,"width":430}
                    """.formatted(scene)))
                .andRespond(withSuccess(image, MediaType.IMAGE_PNG));
    }
}
