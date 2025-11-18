package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/8/12 10:10
 * @Description 车系草稿VO对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesDraftVO {

    /**
     * 车系草稿ID
     */
    private Long id;
    /**
     * 车系VO对象
     */
    private CarSeriesVO carSeriesVO;

}
