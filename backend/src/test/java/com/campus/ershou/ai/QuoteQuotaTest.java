package com.campus.ershou.ai;

import com.campus.ershou.admin.AuditService;
import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.config.AppProperties;
import com.campus.ershou.common.file.FileService;
import com.campus.ershou.goods.GoodsMapper;
import com.campus.ershou.goods.GoodsRow;
import com.campus.ershou.goods.GoodsService;
import com.campus.ershou.user.UserEntity;
import com.campus.ershou.user.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuoteQuotaTest {
    // Use subclass mocks so tests need no JDK bytecode instrumentation.
    private static <T> T stubOf(Class<T> type) {
        return mock(type, withSettings().mockMaker(org.mockito.MockMakers.SUBCLASS));
    }

    private final AppProperties props = new AppProperties();
    private final UserService users = stubOf(UserService.class);
    private final GoodsService goods = stubOf(GoodsService.class);
    private final StringRedisTemplate redis = stubOf(StringRedisTemplate.class);
    private final AiService service = new AiService(users, goods, stubOf(GoodsMapper.class),
            stubOf(FileService.class), null, null, stubOf(AuditService.class), stubOf(AiCompletionClient.class),
            props, redis, new ObjectMapper());

    @Test
    void onlyConfiguredUserSkipsQuoteCounter() {
        GoodsRow row = new GoodsRow();
        row.setId(1L);
        row.setPrice(100);
        when(goods.findVisible(anyLong(), eq(1L))).thenReturn(row);
        props.getAi().setQuoteQuotaExemptUserId(999L);
        service.quote(999L, 1L, "localhost");
        verifyNoInteractions(redis);

        exhaustQuota();
        assertEquals(ErrorCode.AI_DAILY_QUOTA, assertThrows(ApiException.class,
                () -> service.quote(998L, 1L, "localhost")).getErrorCode());
        props.getAi().setQuoteQuotaExemptUserId(null);
        assertEquals(ErrorCode.AI_DAILY_QUOTA, assertThrows(ApiException.class,
                () -> service.quote(999L, 1L, "localhost")).getErrorCode());
    }

    @Test
    void draftStillHasDailyQuota() {
        props.getAi().setQuoteQuotaExemptUserId(999L);
        UserEntity user = new UserEntity();
        user.setVerifyStatus("VERIFIED");
        when(users.requireUser(999L)).thenReturn(user);
        exhaustQuota();
        assertEquals(ErrorCode.AI_DAILY_QUOTA, assertThrows(ApiException.class,
                () -> service.draft(999L, List.of("image"), null)).getErrorCode());
    }

    @SuppressWarnings("unchecked")
    private void exhaustQuota() {
        ValueOperations<String, String> counts = stubOf(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(counts);
        when(counts.increment(anyString())).thenReturn(21L);
    }
}
