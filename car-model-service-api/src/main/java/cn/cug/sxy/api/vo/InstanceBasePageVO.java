package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/8/1 09:50
 * @Description 实例基础分页VO
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class InstanceBasePageVO extends BasePageVO implements Serializable {

    /**
     * 实例基础VO列表
     */
    private List<InstanceBaseVO> instances;

}
