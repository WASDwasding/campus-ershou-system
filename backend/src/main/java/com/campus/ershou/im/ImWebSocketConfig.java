package com.campus.ershou.im;

import com.campus.ershou.common.config.AppProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class ImWebSocketConfig implements WebSocketConfigurer {

    private final ImWebSocketHandler handler;
    private final AppProperties props;

    public ImWebSocketConfig(ImWebSocketHandler handler, AppProperties props) {
        this.handler = handler;
        this.props = props;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/im")
                .setAllowedOriginPatterns(props.getSecurity().getAllowedOriginPatterns().toArray(String[]::new));
    }
}
