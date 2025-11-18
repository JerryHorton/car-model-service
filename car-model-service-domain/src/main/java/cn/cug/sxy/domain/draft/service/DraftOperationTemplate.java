package cn.cug.sxy.domain.draft.service;

import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.Status;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @version 1.0
 * @Date 2025/10/29
 * @Description 草稿操作模板 - 提供统一的草稿操作抽象，避免重复代码
 * @Author jerryhotton
 */

@Slf4j
@Component
public class DraftOperationTemplate {

    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    public DraftOperationTemplate(IEditDraftService editDraftService, ObjectMapper objectMapper) {
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行带草稿的创建操作
     *
     * @param createAction 创建操作
     * @param idExtractor  从实体中提取ID的函数
     * @param bizType      业务类型
     * @param remark       备注
     * @return 实体对象
     */
    public <T> T executeCreate(
            Supplier<T> createAction,
            Function<T, Long> idExtractor,
            BizType bizType,
            String remark) {
        try {
            // 执行创建操作，生成实体
            T entity = createAction.get();
            // 序列化实体内容
            String newContent = objectMapper.writeValueAsString(entity);
            Long targetId = null;
            if (idExtractor != null) {
                targetId = idExtractor.apply(entity);
            }
            // 保存草稿
            saveDraft(targetId, bizType, EditType.CREATE, null, newContent, remark);

            return entity;
        } catch (JsonProcessingException e) {
            log.error("执行创建草稿操作失败 bizType={}, remark={}", bizType, remark, e);
            throw new RuntimeException("草稿操作失败: " + e.getMessage(), e);
        }
    }

    /**
     * 执行带草稿的更新操作
     *
     * @param entity       实体对象（原始状态）
     * @param updateAction 更新操作（修改entity的内容）
     * @param idExtractor  从实体中提取ID的函数
     * @param bizType      业务类型
     * @param remark       备注
     * @param <T>          实体类型
     * @return 更新后的实体对象
     */
    public <T> T executeUpdate(
            T entity,
            Consumer<T> updateAction,
            Function<T, Long> idExtractor,
            BizType bizType,
            String remark) {
        try {
            String originContent = objectMapper.writeValueAsString(entity);
            // 执行更新操作
            updateAction.accept(entity);
            String newContent = objectMapper.writeValueAsString(entity);
            Long targetId = null;
            if (idExtractor != null) {
                targetId = idExtractor.apply(entity);
            }
            // 保存草稿
            saveDraft(targetId, bizType, EditType.UPDATE, originContent, newContent, remark);

            return entity;
        } catch (JsonProcessingException e) {
            log.error("执行更新草稿操作失败 bizType={}, remark={}", bizType, remark, e);
            throw new RuntimeException("草稿操作失败: " + e.getMessage(), e);
        }
    }

    /**
     * 保存草稿
     */
    private void saveDraft(
            Long targetId,
            BizType bizType,
            EditType editType,
            String originContent,
            String newContent,
            String remark) {
        editDraftService.appendDraft(
                CurrentUserContext.sessionId(),
                CurrentUserContext.scopeId(),
                bizType.name(),
                CurrentUserContext.username(),
                editType.name(),
                targetId,
                originContent,
                newContent,
                Status.ENABLED.getCode(),
                remark
        );
    }

}

