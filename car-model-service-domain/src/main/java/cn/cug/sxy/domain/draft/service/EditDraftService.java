package cn.cug.sxy.domain.draft.service;

import cn.cug.sxy.domain.draft.adapter.repository.IEditDraftRepository;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/9/16 16:06
 * @Description 编辑草稿服务实现
 * @Author jerryhotton
 */

@Service
public class EditDraftService implements IEditDraftService {

    private final IEditDraftRepository editDraftRepository;

    public EditDraftService(IEditDraftRepository editDraftRepository) {
        this.editDraftRepository = editDraftRepository;
    }

    @Override
    public void appendDraft(Long sessionId, String scopeId, String bizType, String operator,
                            String opType, Long targetId, String oldContent, String newContent, String status, String remark) {
        if (StringUtils.isAnyBlank(bizType, operator, opType) || (!EditType.DELETE.name().equals(opType) && StringUtils.isBlank(newContent))) {
            throw new IllegalArgumentException("参数不能为空");
        }
        // 查询当前会话下的是否已存在指定业务ID的草稿记录
        EditDraftEntity exist = editDraftRepository.findBySessionAndBiz(sessionId, scopeId, bizType, targetId);
        // 如果存在，则更新草稿内容
        if (exist != null) {
            // 草稿内容与原内容相同，删除草稿
            if (StringUtils.equals(oldContent, newContent)) {
                editDraftRepository.deleteByDraftId(exist.getId());
                return;
            }
            exist.update(newContent, opType, status, remark);
            editDraftRepository.update(exist);
            return;
        }
        // 如果不存在，则创建新的草稿记录
        Integer next = editDraftRepository.nextSeqNo(sessionId);
        EditDraftEntity draftEntity = EditDraftEntity.builder()
                .sessionId(sessionId)
                .scopeId(scopeId)
                .bizType(bizType)
                .operator(operator)
                .opType(opType)
                .targetId(targetId)
                .seqNo(next)
                .newContent(newContent)
                .status(status)
                .remark(remark)
                .createdTime(LocalDateTime.now())
                .build();
        editDraftRepository.save(draftEntity);
    }

    @Override
    public void deleteBySession(Long sessionId) {
        editDraftRepository.deleteBySession(sessionId);
    }

    @Override
    public Optional<EditDraftEntity> findDraftByTargetId(Long sessionId, String scopeId, Long targetId, BizType bizType) {
        return Optional.ofNullable(editDraftRepository.findBySessionAndBiz(sessionId, scopeId, bizType.name(), targetId));
    }

    @Override
    public EditDraftPage queryCurrentDraft(String scopeId, Long sessionId, String opType, Integer pageNo, Integer pageSize) {
        return editDraftRepository.findByScopeAndSession(scopeId, sessionId, opType, pageNo, pageSize);
    }

    @Override
    public boolean enableDraft(Long draftId) {
        return editDraftRepository.enableByDraftId(draftId);
    }

    @Override
    public boolean disableDraft(Long draftId) {
        return editDraftRepository.disableByDraftId(draftId);
    }

    @Override
    public boolean deleteDraft(Long draftId) {
        return editDraftRepository.deleteByDraftId(draftId);
    }

}
