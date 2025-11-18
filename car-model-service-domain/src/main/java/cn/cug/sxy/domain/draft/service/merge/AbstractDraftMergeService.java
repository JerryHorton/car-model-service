package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.adapter.repository.IEditDraftRepository;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.Status;
import jakarta.annotation.Resource;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/16 17:37
 * @Description 草稿合并服务抽象类
 * @Author jerryhotton
 */

public abstract class AbstractDraftMergeService<T> implements IDraftMergeService<T> {

    @Resource
    protected IEditDraftRepository draftRepository;

    @Override
    public List<T> mergeList(List<T> officialList) {
        // 获取指定业务类型的草稿实体
        List<EditDraftEntity> drafts = draftRepository.findDraftByUserAndBiz(getBizType().name());
        if (CollectionUtils.isEmpty(drafts)) {
            return officialList;
        }
        List<T> result;
        // 构建目标ID到草稿内容的映射
        Map<Long, T> officialMap = officialList.stream()
                .collect(Collectors.toMap(
                        this::getBizKey,
                        draft -> draft,
                        (oldValue, newValue) -> newValue
                ));
        for (EditDraftEntity draft : drafts) {
            T official = draft.getTargetId() != null ? officialMap.get(draft.getTargetId()) : null;
            String opt = draft.getOpType();
            if (official != null) {
                switch (opt) {
                    case "UPDATE" -> {
                        T updated = toViewFromDraft(draft);
                        copyReadonlyForUpdate(official, updated);
                        officialMap.put(getBizKey(official), updated);
                    }
                    case "DELETE" -> {
                        // 草稿操作类型为删除，修改正式数据状态为删除状态
                        setStatus(Status.DELETED, official);
                        officialMap.put(getBizKey(official), official);
                    }
                }
            } else if (EditType.CREATE.name().equals(opt)) {
                // 草稿操作类型为创建，根据子类实现添加到正式数据列表
                addCreated(officialMap, draft);
            }
        }
        result = new ArrayList<>(officialMap.values());

        return result;
    }

    protected void addCreated(Map<Long, T> officialMap, EditDraftEntity draft) {

    }

    @Override
    public T merge(T official) {
        return mergeList(List.of(official)).get(0);
    }

    /**
     * 从草稿实体转换为视图对象
     *
     * @param draft 草稿实体
     * @return 视图对象
     */
    protected abstract T toViewFromDraft(EditDraftEntity draft);

    /**
     * 获取目标对象的ID
     *
     * @param target 目标对象
     * @return ID
     */
    protected abstract Long getBizKey(T target);

    /**
     * 获取业务类型
     *
     * @return 业务类型
     */
    protected abstract BizType getBizType();

    /**
     * 设置编辑类型
     *
     * @param status 编辑状态
     * @param target 目标对象
     */
    protected abstract void setStatus(Status status, T target);

    /**
     * 复制只读属性到更新对象
     *
     * @param official 正式对象
     * @param update   更新对象
     */
    protected abstract void copyReadonlyForUpdate(T official, T update);

}
