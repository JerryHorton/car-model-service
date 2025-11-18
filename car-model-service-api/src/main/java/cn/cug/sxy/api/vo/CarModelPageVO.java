package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车型分页视图对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelPageVO extends BasePageVO {

    /**
     * 车型列表
     */
    private List<CarModelVO> models;

}

