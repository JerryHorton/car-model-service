package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/22 10:14
 * @Description 车系草稿分页VO
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesDraftPageVO extends BasePageVO {

    /**
     * 车系草稿列表
     */
    private List<CarSeriesDraftVO> carSeriesDrafts;

}
