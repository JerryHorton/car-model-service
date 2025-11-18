package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IEditDraftService;
import cn.cug.sxy.api.dto.AcquireRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.AcquireResultVO;
import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.draft.service.EditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.flow.IEditFlowService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.types.exception.AppException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @version 1.0
 * @Date 2025/9/18 09:14
 * @Description 编辑草稿控制器
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/lock/")
public class EditDraftController implements IEditDraftService {

    private final Map<String, IEditFlowService> editFlowServiceMap;
    private final ToVOConverter toVOConverter;
    private final EditDraftService editDraftService;

    public EditDraftController(
            Map<String, IEditFlowService> editFlowServiceMap,
            ToVOConverter toVOConverter, EditDraftService editDraftService) {
        this.editFlowServiceMap = editFlowServiceMap;
        this.toVOConverter = toVOConverter;
        this.editDraftService = editDraftService;
    }

    @RequestMapping(value = "acquire_edit_lock", method = RequestMethod.POST)
    @Override
    public Response<AcquireResultVO> acquireEditLock(@RequestBody @Valid AcquireRequestDTO requestDTO) {
        Long sessionId = CurrentUserContext.sessionId();
        String bizType = requestDTO.getBizType();
        Long bizKey = requestDTO.getBizKey();
        Long ttl = requestDTO.getTtl();
        log.info("执行获取编辑锁 username={}, sessionId={}, bizType={}, bizKey={}, ttl={}",
                CurrentUserContext.username(), sessionId, bizType, bizKey, ttl);

        return ControllerHelper.execute(() -> {
            // 调用编辑锁服务获取编辑锁
            IEditFlowService editFlowService = editFlowServiceMap.get(requestDTO.getBizType());
            if (editFlowService == null) {
                log.error("未找到对应的编辑锁服务 bizType={}", requestDTO.getBizType());
                throw new AppException("未找到对应的编辑锁服务");
            }
            AcquireResult acquireResult = editFlowService.acquire(sessionId, bizType, bizKey, ttl);
            AcquireResultVO acquireResultVO = toVOConverter.convertToAcquireResultVO(acquireResult);
            log.info("执行获取编辑锁成功 username={}, sessionId={}, bizType={}, bizKey={}, ttl={}, result={}",
                    CurrentUserContext.username(), acquireResult.getSessionId(), bizType, bizKey, ttl, acquireResult.isSuccess());

            return acquireResultVO;
        }, "获取编辑锁 bizType=" + bizType + " bizKey=" + bizKey);
    }

    @RequestMapping(value = "release_edit_lock", method = RequestMethod.POST)
    @Override
    public Response<Boolean> releaseEditLock(@RequestParam Long bizKey, @RequestParam String bizType) {
        log.info("执行释放编辑锁 username={}, bizKey={}",
                CurrentUserContext.username(), bizKey);

        return ControllerHelper.executeWithFailureData(() -> {
            // 调用编辑锁服务释放编辑锁
            IEditFlowService editFlowService = editFlowServiceMap.get(bizType);
            if (editFlowService == null) {
                log.error("未找到对应的编辑锁服务 bizType={}", bizType);
                throw new AppException("未找到对应的编辑锁服务");
            }
            boolean releaseResult = editFlowService.release(bizKey);
            log.info("执行释放编辑锁成功 username={}, bizKey={}, result={}",
                    CurrentUserContext.username(), bizKey, releaseResult);
            return releaseResult;
        }, "释放编辑锁 bizKey=" + bizKey, false);
    }

    @RequestMapping(value = "allocate_session", method = RequestMethod.POST)
    @Override
    public Response<Long> allocateSession(@RequestParam String bizType) {
        String username = CurrentUserContext.username();
        log.info("执行为当前会话分配一个会话 username={}", username);

        return ControllerHelper.execute(() -> {
            // 调用编辑锁服务为当前会话分配一个会话
            IEditFlowService editFlowService = editFlowServiceMap.get(bizType);
            if (editFlowService == null) {
                log.error("未找到对应的编辑锁服务 bizType={}", bizType);
                throw new AppException("未找到对应的编辑锁服务");
            }
            Long sessionId = editFlowService.allocateSession(username);
            log.info("执行为当前会话分配一个会话成功 username={}, sessionId={}", username, sessionId);
            return sessionId;
        }, "分配会话 username=" + username);
    }

    @Override
    public Response<Boolean> enableDraft(Long draftId) {
        log.info("执行启用指定草稿ID的草稿 username={}, draftId={}",
                CurrentUserContext.username(), draftId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean enableResult = editDraftService.enableDraft(draftId);
            log.info("执行启用指定草稿ID的草稿成功 username={}, draftId={}, result={}", CurrentUserContext.username(), draftId, enableResult);
            return enableResult;
        }, "启用草稿 draftId=" + draftId, false);
    }

    @RequestMapping(value = "disable_draft", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableDraft(@RequestParam Long draftId) {
        log.info("执行禁用指定草稿ID的草稿 username={}, draftId={}",
                CurrentUserContext.username(), draftId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean disableResult = editDraftService.disableDraft(draftId);
            log.info("执行禁用指定草稿ID的草稿成功 username={}, draftId={}, result={}", CurrentUserContext.username(), draftId, disableResult);
            return disableResult;
        }, "禁用草稿 draftId=" + draftId, false);
    }

    @RequestMapping(value = "delete_draft", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteDraft(@RequestParam Long draftId) {
        log.info("执行删除指定草稿ID的草稿 username={}, draftId={}",
                CurrentUserContext.username(), draftId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean deleteResult = editDraftService.deleteDraft(draftId);
            log.info("执行删除指定草稿ID的草稿成功 username={}, draftId={}, result={}", CurrentUserContext.username(), draftId, deleteResult);
            return deleteResult;
        }, "删除草稿 draftId=" + draftId, false);
    }

    @RequestMapping(value = "submit_draft", method = RequestMethod.POST)
    @Override
    public Response<Boolean> submitDraft(@RequestBody List<Long> draftIds) {
        log.info("执行提交草稿 username={}, sessionId={}, draftIds={}",
                CurrentUserContext.username(), CurrentUserContext.sessionId(), draftIds);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean submitResult = true;//editDraftService.submitDraft(draftIds);
            log.info("执行提交草稿成功 username={}, draftIds={}, result={}", CurrentUserContext.username(), draftIds, submitResult);
            return submitResult;
        }, "提交草稿", false);
    }

}
