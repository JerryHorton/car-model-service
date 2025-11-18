package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车型更新请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelUpdateRequestDTO {

    /**
     * 车型ID
     */
    @NotNull(message = "车型ID不能为空")
    private Long modelId;
    /**
     * 车型编码
     */
    @NotBlank(message = "车型编码不能为空")
    private String modelCode;
    /**
     * 车型名称
     */
    @NotBlank(message = "车型名称不能为空")
    private String modelName;
    /**
     * 动力类型
     */
    @NotBlank(message = "动力类型不能为空")
    private String powerType;
    /**
     * 车型状态
     */
    private String status;
    /**
     * 车型描述
     */
    private String description;
    /**
     * 车型图标文件
     */
    private MultipartFile iconFile;
     /**
     * 业务ID
     */
    @NotBlank(message = "业务ID不能为空")
    private String bizId;

}

