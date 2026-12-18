package com.campusfood.rider.service;

import com.campusfood.rider.domain.vo.DeliveryPhotoVo;
import java.util.List;
import java.util.Map;

/** 骑手配送订单、批次与送达凭证查询服务接口。 */
public interface IRiderOrderService {
    List<Map<String, Object>> list(String rider, String scope, int offset);

    Map<String, Object> detail(String rider, String id);

    DeliveryPhotoVo deliveryPhoto(String rider, String id);

    Map<String, Object> batches();
}
