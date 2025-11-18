package cn.cug.sxy.test.domain.draft;

import cn.cug.sxy.domain.draft.adapter.repository.IEditSessionRepository;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;
import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.infrastructure.dao.IEditDraftDao;
import cn.cug.sxy.infrastructure.dao.po.EditDraftPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;

@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
public class DraftTest {

    @Resource
    private IEditDraftDao editDraftDao;

    @Resource
    private IEditDraftService editDraftService;

    @Test
    public void insertDraft() throws InterruptedException {

        EditDraftPO draft = new EditDraftPO();
        draft.setScopeId("TEST");
        draft.setSessionId(68L);
        draft.setOpType("CREATE");
        draft.setNewContent("{}");
        draft.setBizType("TEST");
        draft.setOperator("TEST");
        draft.setStatus("TEST");
        draft.setSeqNo(0);

        // 使用 CountDownLatch 等待所有线程执行完毕
        CountDownLatch latch = new CountDownLatch(100); // 等待300个线程

        for (int i = 0; i < 100; i++) {
            new Thread(() -> {
                for (int j = 0; j < 2000; j++) {
                    editDraftDao.insert(draft);
                }
                latch.countDown(); // 完成一个线程的任务后减1
            }).start();
        }

        latch.await(); // 等待直到所有线程都执行完毕
        log.info("All threads have finished executing.");
    }

    @Test
    public void testQuery() {
        LocalDateTime startTime = LocalDateTime.now();
        EditDraftPage draft = editDraftService.queryCurrentDraft("TEST", 68L, "CREATE", 1, 100);
        LocalDateTime endTime = LocalDateTime.now();
        log.info("Query draft cost: {} ms", Duration.between(startTime, endTime).toMillis());
    }

}
