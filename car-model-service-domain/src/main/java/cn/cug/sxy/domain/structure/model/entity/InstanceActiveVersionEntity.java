package cn.cug.sxy.domain.structure.model.entity;

import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射实体
 * @Author Auto
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class InstanceActiveVersionEntity {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 实例编码
     */
    private InstanceCode instanceCode;

    /**
     * 当前启用的实例版本ID
     */
    private InstanceId activeInstanceId;

    /**
     * 当前启用的版本号
     */
    private String activeVersion;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    /**
     * 创建映射实体
     */
    public static InstanceActiveVersionEntity create(
            InstanceCode instanceCode,
            InstanceId activeInstanceId,
            String activeVersion,
            String creator) {
        return InstanceActiveVersionEntity.builder()
                .instanceCode(instanceCode)
                .activeInstanceId(activeInstanceId)
                .activeVersion(activeVersion)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 更新启用的版本
     */
    public void updateActiveVersion(InstanceId activeInstanceId, String activeVersion) {
        this.activeInstanceId = activeInstanceId;
        this.activeVersion = activeVersion;
        this.updatedTime = LocalDateTime.now();
    }

}

