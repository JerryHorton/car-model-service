package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板启用版本映射持久化对象
 * @Author Auto
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateActiveVersionPO extends BasePO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 模板编码
     */
    private String templateCode;

    /**
     * 当前启用的模板版本ID
     */
    private Long activeTemplateId;

    /**
     * 当前启用的版本号
     */
    private String activeVersion;

}

