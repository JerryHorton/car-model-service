package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @version 1.0
 * @Date 2025/8/8 16:32
 * @Description 车型草稿VO对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelDraftVO implements Serializable {

    /**
     * 车型草稿ID
     */
    private Long id;
    /**
     * 车型VO对象
     */
    private CarModelVO carModel;

}
