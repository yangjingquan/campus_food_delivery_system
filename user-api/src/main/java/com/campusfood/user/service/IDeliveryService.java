package com.campusfood.user.service;

import com.campusfood.user.domain.vo.DeliveryPhotoVo;
import java.util.Map;

/** 配送履约、位置共享与内部调用鉴权服务接口。 */
public interface IDeliveryService {
    Map<String, Object> userLocation(long userId, String orderId);

    DeliveryPhotoVo userDeliveryPhoto(long userId, String orderId);

    Map<String, Object> merchantLocation(String merchant, String orderId);

    Map<String, Object> merchantStatus(String merchant, String orderId, String action);

    Map<String, Object> pickup(String token, String riderId);

    Map<String, Object> pickup(String token, String riderId, boolean rejectDuplicate);

    Map<String, Object> riderComplete(String riderId, String orderId, byte[] photo);

    Map<String, Object> riderLocation(String riderId, String orderId, Map<String, Object> body);

    Map<String, Object> updateStatus(String orderId, Map<String, Object> body);

    Map<String, Object> updateLocation(String orderId, Map<String, Object> body);

    void requireInternalKey(String supplied);
}
