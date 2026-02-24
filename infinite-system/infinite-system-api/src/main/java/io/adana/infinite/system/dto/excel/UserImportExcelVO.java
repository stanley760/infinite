package io.adana.infinite.system.dto.excel;

import cn.idev.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户导入Excel VO
 * <p>
 * 用于用户批量导入的Excel模板定义
 * </p>
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户导入Excel VO")
public class UserImportExcelVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty("用户编号")
    @Schema(description = "用户编号")
    private String userNo;

    @ExcelProperty("用户名")
    @Schema(description = "用户名")
    private String username;

    @ExcelProperty("昵称")
    @Schema(description = "昵称")
    private String nickName;

    @ExcelProperty("部门编号")
    @Schema(description = "部门编号")
    private String deptNo;

    @ExcelProperty("手机号")
    @Schema(description = "手机号")
    private String phone;

    @ExcelProperty("邮箱")
    @Schema(description = "邮箱")
    private String email;

    @ExcelProperty(value = "性别")
    @Schema(description = "性别（男/女/未知）")
    private String gender;

    @ExcelProperty(value = "状态", converter = UserStatusConverter.class)
    @Schema(description = "状态（启用/禁用）")
    private String status;

    @ExcelProperty("备注")
    @Schema(description = "备注")
    private String remark;
}
