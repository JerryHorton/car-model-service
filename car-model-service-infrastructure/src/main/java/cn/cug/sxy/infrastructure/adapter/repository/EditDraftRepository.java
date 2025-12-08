package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.draft.adapter.repository.IEditDraftRepository;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.infrastructure.dao.IEditDraftDao;
import cn.cug.sxy.infrastructure.dao.converter.EditDraftConverter;
import cn.cug.sxy.infrastructure.dao.po.EditDraftPO;
import cn.cug.sxy.types.enums.Status;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/16 16:10
 * @Description 编辑草稿仓储实现类
 * @Author jerryhotton
 */

@Repository
public class EditDraftRepository implements IEditDraftRepository {

    private final IEditDraftDao editDraftDao;

    public EditDraftRepository(IEditDraftDao editDraftDao) {
        this.editDraftDao = editDraftDao;
    }

    @Override
    public void save(EditDraftEntity draftEntity) {
        EditDraftPO po = EditDraftConverter.toPO(draftEntity);
        editDraftDao.insert(po);
        draftEntity.setId(po.getId());
    }

    @Override
    public void update(EditDraftEntity draftEntity) {
        EditDraftPO po = EditDraftConverter.toPO(draftEntity);
        editDraftDao.update(po);
    }

    @Override
    public EditDraftPage findByScopeAndSession(String scopeId, Long sessionId, String opType, Integer pageNo, Integer pageSize) {
        PageHelper.startPage(pageNo, pageSize);
        List<EditDraftPO> editDraftPOS = editDraftDao.selectByScopeAndSession(scopeId, sessionId, opType);
        PageInfo<EditDraftPO> pageInfo = new PageInfo<>(editDraftPOS);
        List<EditDraftEntity> editDraftEntities = EditDraftConverter.toEntityList(editDraftPOS);

        return EditDraftPage.builder()
                .editDrafts(editDraftEntities)
                .total(pageInfo.getTotal())
                .totalPages(pageInfo.getPages())
                .currentPage(pageInfo.getPageNum())
                .build();
    }

    @Override
    public List<EditDraftEntity> findDraftByUserAndBiz(String bizType) {
        String username = CurrentUserContext.username();
        List<EditDraftPO> editDraftPOS = editDraftDao.selectByUserAndBiz(username, bizType);
        return EditDraftConverter.toEntityList(editDraftPOS);
    }

    @Override
    public Integer nextSeqNo(Long sessionId) {
        Integer n = editDraftDao.nextSeqNo(sessionId);
        return n == null ? 1 : n + 1;
    }

    @Override
    public void deleteBySession(Long sessionId) {
        editDraftDao.deleteBySession(sessionId);
    }

    @Override
    public EditDraftEntity findBySessionAndBiz(Long sessionId, String scopeId, String bizType, Long targetId) {
        EditDraftPO po = editDraftDao.selectBySessionAndBiz(sessionId, scopeId, bizType, targetId);
        return EditDraftConverter.toEntity(po);
    }

    @Override
    public boolean enableByDraftId(Long draftId) {
        return editDraftDao.updateStatus(draftId, Status.ENABLED) > 0;
    }

    @Override
    public boolean deleteByDraftId(Long draftId) {
        return editDraftDao.deleteByDraftId(draftId) > 0;
    }

    @Override
    public boolean disableByDraftId(Long draftId) {
        return editDraftDao.updateStatus(draftId, Status.DISABLED) > 0;
    }

    @Override
    public EditDraftEntity findById(Long draftId) {
        EditDraftPO po = editDraftDao.selectById(draftId);
        return EditDraftConverter.toEntity(po);
    }

    @Override
    public List<EditDraftEntity> findByIds(List<Long> draftIds) {
        if (draftIds == null || draftIds.isEmpty()) {
            return List.of();
        }
        List<EditDraftPO> pos = editDraftDao.selectByIds(draftIds);
        return EditDraftConverter.toEntityList(pos);
    }

}
