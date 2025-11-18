package cn.cug.sxy.test.domain.event;

import cn.cug.sxy.middeware.publish.IEventPublisher;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @version 1.0
 * @Date 2025/9/23 11:28
 * @Description 事件测试
 * @Author jerryhotton
 */

@Slf4j
@SpringBootTest
@RunWith(SpringRunner.class)
public class EventTest {

    @Resource
    private IEventPublisher eventPublisher;

    @Resource
    private TestEvent testEvent;

    @Test
    public void test_publishEvent() throws InterruptedException {
        for (int i = 0; i < 10; i++) {
            new Thread(new EventRunnable()).start();
        }
        new CountDownLatch(1).await();
    }

    public class EventRunnable implements Runnable {

        @Override
        public void run() {
            for (int i = 0; i < 10; i++) {
                eventPublisher.publishEvent(testEvent.buildEventMessage("test" + Thread.currentThread().getId()), "", "default.queue");
            }
        }

    }


}
