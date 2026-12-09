package com.campus.ershou.order;

import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.util.Randoms;
import com.campus.ershou.common.util.Times;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ShipmentService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ShipmentMapper shipmentMapper;
    private final OrderMapper orderMapper;

    public ShipmentService(ShipmentMapper shipmentMapper, OrderMapper orderMapper) {
        this.shipmentMapper = shipmentMapper;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public Map<String, Object> start(long userId, long orderId) {
        OrderRecord order = requireParty(userId, orderId);
        if (!"PAID".equals(order.getStatus())) {
            throw ApiException.of(ErrorCode.ORDER_STATUS_INVALID, "只有待面交的订单可以演示配送");
        }
        ShipmentRow existing = shipmentMapper.findByOrder(orderId);
        if (existing != null) {
            return view(existing);
        }
        ShipmentRow row = new ShipmentRow();
        row.setOrderId(orderId);
        row.setTrackingNo("S" + STAMP.format(LocalDateTime.now(Times.SHANGHAI)) + Randoms.digits(4));
        row.setDisclaimer(ShipmentMapper.DISCLAIMER);
        row.setCreatedBy(userId);
        try {
            shipmentMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            ShipmentRow raced = shipmentMapper.findByOrder(orderId);
            if (raced != null) {
                return view(raced);
            }
            throw ex;
        }
        return view(shipmentMapper.findByOrder(orderId));
    }

    @Transactional
    public Map<String, Object> advance(long userId, long orderId) {
        requireParty(userId, orderId);
        ShipmentRow row = shipmentMapper.findByOrder(orderId);
        if (row == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        String next = switch (row.getStatus()) {
            case "PICKED_UP" -> "IN_TRANSIT";
            case "IN_TRANSIT" -> "DELIVERED";
            default -> null;
        };
        if (next == null) {
            throw ApiException.of(ErrorCode.ORDER_STATUS_INVALID, "模拟配送已经签收");
        }
        if (shipmentMapper.advance(orderId, row.getStatus(), next) != 1) {
            throw ApiException.of(ErrorCode.ORDER_STATUS_INVALID);
        }
        return view(shipmentMapper.findByOrder(orderId));
    }

    public Map<String, Object> viewOf(long orderId) {
        return view(shipmentMapper.findByOrder(orderId));
    }

    public String status(long orderId) {
        ShipmentRow row = shipmentMapper.findByOrder(orderId);
        return row == null ? null : row.getStatus();
    }

    private OrderRecord requireParty(long userId, long orderId) {
        OrderRecord order = orderMapper.findById(orderId);
        if (order == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        if (order.getBuyerId() == null || order.getSellerId() == null
                || (order.getBuyerId() != userId && order.getSellerId() != userId)) {
            throw ApiException.of(ErrorCode.FORBIDDEN);
        }
        return order;
    }

    private static Map<String, Object> view(ShipmentRow row) {
        if (row == null) {
            return null;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("trackingNo", row.getTrackingNo());
        data.put("status", row.getStatus());
        data.put("simulated", true);
        data.put("disclaimer", row.getDisclaimer());
        data.put("createdAt", Times.at(row.getCreatedAt()));
        data.put("updatedAt", Times.at(row.getUpdatedAt()));
        return data;
    }
}
