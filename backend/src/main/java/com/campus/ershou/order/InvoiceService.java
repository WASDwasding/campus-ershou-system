package com.campus.ershou.order;

import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.util.Times;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class InvoiceService {

    private final InvoiceMapper invoiceMapper;
    private final OrderMapper orderMapper;

    public InvoiceService(InvoiceMapper invoiceMapper, OrderMapper orderMapper) {
        this.invoiceMapper = invoiceMapper;
        this.orderMapper = orderMapper;
    }

    public Map<String, Object> get(long userId, long orderId) {
        OrderRecord order = requireParty(userId, orderId);
        InvoiceRow row = invoiceMapper.findByOrder(order.getId());
        if (row == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        return full(row);
    }

    public Map<String, Object> summary(long orderId) {
        InvoiceRow row = invoiceMapper.findByOrder(orderId);
        if (row == null) {
            return null;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("invoiceNo", row.getInvoiceNo());
        data.put("status", row.getStatus());
        data.put("simulated", true);
        data.put("disclaimer", row.getDisclaimer());
        return data;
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

    private static Map<String, Object> full(InvoiceRow row) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("invoiceNo", row.getInvoiceNo());
        data.put("simulated", true);
        data.put("status", row.getStatus());
        data.put("goodsTitle", row.getGoodsTitle());
        data.put("amount", row.getAmount());
        data.put("taxNo", row.getTaxNo());
        data.put("issuerName", row.getIssuerName());
        data.put("disclaimer", row.getDisclaimer());
        data.put("issuedAt", Times.at(row.getIssuedAt()));
        data.put("voidedAt", Times.at(row.getVoidedAt()));
        return data;
    }
}
