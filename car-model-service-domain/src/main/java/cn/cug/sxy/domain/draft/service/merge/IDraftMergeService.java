package cn.cug.sxy.domain.draft.service.merge;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/16 17:30
 * @Description 草稿合并服务接口
 * @Author jerryhotton
 */

public interface IDraftMergeService<T> {

    /**
     * 合并草稿列表
     *
     * @param officialList 正式数据列表
     * @return 合并后的列表
     */
    List<T> mergeList(List<T> officialList);

    /**
     * 合并草稿
     *
     * @param official 正式数据实体
     * @return 合并后的实体
     */
    T merge(T official);

}
