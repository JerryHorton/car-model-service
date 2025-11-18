package cn.cug.sxy.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/9/17 14:34
 * @Description 编辑类型
 * @Author jerryhotton
 */

@Getter
@AllArgsConstructor
public enum EditType {

    /**
     * 新增
     */
    CREATE,
    /**
     * 更新
     */
    UPDATE,
    /**
     * 删除
     */
    DELETE;


}
