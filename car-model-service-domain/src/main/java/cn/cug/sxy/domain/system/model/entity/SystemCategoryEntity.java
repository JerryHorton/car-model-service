package cn.cug.sxy.domain.system.model.entity;

import cn.cug.sxy.domain.system.model.valobj.CategoryCode;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.types.common.BaseEntity;
import cn.cug.sxy.types.enums.Status;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/7/25 17:45
 * @Description
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class SystemCategoryEntity extends BaseEntity {

    /**
     * 系统大类ID
     */
    private CategoryId categoryId;
    /**
     * 系统大类编码（值对象）
     */
    private CategoryCode categoryCode;
    /**
     * 系统大类名称
     */
    private String categoryName;
    /**
     * 系统大类英文名称
     */
    private String categoryNameEn;
    /**
     * 排序顺序，用于界面展示排序
     */
    private Integer sortOrder;

    public static SystemCategoryEntity create(CategoryCode categoryCode, String categoryName,
                                              String categoryNameEn, Integer sortOrder, String creator) {
        return SystemCategoryEntity.builder()
                .categoryCode(categoryCode)
                .categoryName(categoryName)
                .categoryNameEn(categoryNameEn)
                .sortOrder(sortOrder != null ? sortOrder : 0)
                .status(Status.ENABLED)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    public SystemCategoryEntity update(CategoryCode categoryCode, String categoryName, String categoryNameEn, Integer sortOrder, Status status) {
        this.categoryCode = categoryCode;
        this.categoryName = categoryName;
        this.categoryNameEn = categoryNameEn;
        this.setStatus(status);
        if (sortOrder != null) {
            this.sortOrder = sortOrder;
        }
        return this;
    }

    public void updateStatus(Status status) {
        this.setStatus(status);
    }

    public void disable() {
        this.setStatus(Status.DISABLED);
    }

    public void enable() {
        this.setStatus(Status.ENABLED);
    }

    public void delete() {
        this.setStatus(Status.DELETED);
    }

}
