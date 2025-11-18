package cn.cug.sxy.domain.usage.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/13 09:56
 * @Description 用法详情实体
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UsageDetailEntity {

    /**
     * 用法
     */
    private UsageEntity usage;
    /**
     * 配置组合
     */
    private List<UsageConfigCombinationEntity> configCombinations;

}
