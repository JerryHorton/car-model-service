package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/7/29 17:48
 * @Description 模板基础分页VO
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateBasePageVO extends BasePageVO implements Serializable {

    /**
     * 模板列表
     */
    private List<TemplateBaseVO> templates;

}
