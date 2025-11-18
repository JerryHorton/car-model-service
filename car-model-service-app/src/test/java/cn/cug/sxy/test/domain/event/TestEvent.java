package cn.cug.sxy.test.domain.event;

import cn.cug.sxy.middeware.model.BaseEvent;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @version 1.0
 * @Date 2025/9/23 11:29
 * @Description 测试事件
 * @Author jerryhotton
 */

@Component
public class TestEvent extends BaseEvent<String> {

    @Override
    public EventMessage<String> buildEventMessage(String data) {
        return EventMessage.<String>builder()
                .id(UUID.randomUUID().toString())
                .topic(topic())
                .timestamp(LocalDateTime.now())
                .data(data)
                .build();
    }

    @Override
    public String topic() {
        return "test";
    }

}
