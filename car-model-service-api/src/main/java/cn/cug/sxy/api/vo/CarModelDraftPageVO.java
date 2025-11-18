package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/8/8 16:32
 * @Description 车型草稿VO对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelDraftPageVO extends BasePageVO implements Serializable {

    /**
     * 车型草稿列表
     */
    private List<CarModelDraftVO> carModelDrafts;

}
