package cn.cug.sxy.domain.draft.service;

import cn.cug.sxy.domain.draft.adapter.repository.IEditSessionRepository;
import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditSessionStatus;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/9/16 15:01
 * @Description 编辑会话服务实现
 * @Author jerryhotton
 */

@Service
public class EditSessionService implements IEditSessionService {

    private final IEditSessionRepository editSessionRepository;

    public EditSessionService(IEditSessionRepository editSessionRepository) {
        this.editSessionRepository = editSessionRepository;
    }

    @Override
    public EditSessionEntity create(String bizType, String editor, String editorDisplayName, LocalDateTime expireTime) {
        if (StringUtils.isAnyBlank(bizType, editor)) {
            throw new IllegalArgumentException("bizType/editor 不能为空");
        }
        // 业务上应在上层确保唯一会话（预占锁成功后再创建）
        LocalDateTime now = LocalDateTime.now();
        EditSessionEntity entity = EditSessionEntity.builder()
                .bizType(bizType)
                .editor(editor)
                .editorDisplayName(editorDisplayName)
                .status(EditSessionStatus.ACTIVE)
                .startTime(now)
                .lastActiveTime(now)
                .expireTime(expireTime == null ? now.plusMinutes(60) : expireTime)
                .createdTime(now)
                .updatedTime(now)
                .version(1L)
                .build();
        editSessionRepository.save(entity);

        return entity;
    }

    @Override
    public EditSessionEntity findActive(String bizType, Long bizKey) {
        return editSessionRepository.findActiveByBiz(bizType, bizKey).orElse(null);
    }

    @Override
    public boolean refresh(Long sessionId, LocalDateTime newExpireTime) {
        Optional<EditSessionEntity> opt = editSessionRepository.findById(sessionId);
        if (opt.isEmpty()) {
            return false;
        }
        EditSessionEntity e = opt.get();
        if (!EditSessionStatus.ACTIVE.equals(e.getStatus())) {
            return false;
        }
        e.setLastActiveTime(LocalDateTime.now());
        if (newExpireTime != null) {
            e.setExpireTime(newExpireTime);
        }
        e.setVersion(e.getVersion() == null ? 1L : e.getVersion() + 1);

        return editSessionRepository.update(e);
    }

    @Override
    public boolean expire(Long sessionId) {
        Optional<EditSessionEntity> opt = editSessionRepository.findById(sessionId);
        if (opt.isEmpty()) {
            return false;
        }
        EditSessionEntity sessionEntity = opt.get();
        if (!EditSessionStatus.ACTIVE.equals(sessionEntity.getStatus())) {
            return true;
        }
        sessionEntity.setStatus(EditSessionStatus.EXPIRED);
        sessionEntity.setUpdatedTime(LocalDateTime.now());
        sessionEntity.setVersion(sessionEntity.getVersion() == null ? 1L : sessionEntity.getVersion() + 1);

        return editSessionRepository.update(sessionEntity);
    }

    @Override
    public boolean isActive(Long sessionId) {
        if (sessionId == null) {
            return false;
        }
        Optional<EditSessionEntity> opt = editSessionRepository.findById(sessionId);
        if (opt.isEmpty()) {
            return false;
        }
        EditSessionEntity e = opt.get();

        return EditSessionStatus.ACTIVE.equals(e.getStatus());
    }

    @Override
    public boolean reActivateSession(Long sessionId) {
        Optional<EditSessionEntity> opt = editSessionRepository.findById(sessionId);
        if (opt.isEmpty()) {
            return false;
        }
        EditSessionEntity e = opt.get();
        if (!EditSessionStatus.ARCHIVED.equals(e.getStatus())) {
            return false;
        }
        e.setStatus(EditSessionStatus.ACTIVE);
        e.setLastActiveTime(LocalDateTime.now());
        e.setVersion(e.getVersion() == null ? 1L : e.getVersion() + 1);

        return editSessionRepository.update(e);
    }

    @Override
    public Long findLastActiveSessionId(String username) {
        return editSessionRepository.findLastActiveSessionId(username).orElse(null);
    }

}
