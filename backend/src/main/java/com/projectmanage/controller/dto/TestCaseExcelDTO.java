package com.projectmanage.controller.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 测试用例 Excel 导入导出模型
 */
@Data
@ColumnWidth(20)
public class TestCaseExcelDTO {

    @ExcelIgnore
    private Long id;

    @ExcelProperty("用例编号")
    @ColumnWidth(12)
    private String caseNo;

    @ExcelProperty("用例标题")
    @ColumnWidth(35)
    private String title;

    @ExcelProperty("用例描述")
    @ColumnWidth(30)
    private String description;

    @ExcelProperty("前置条件")
    @ColumnWidth(25)
    private String precondition;

    @ExcelProperty("测试步骤")
    @ColumnWidth(40)
    private String steps;

    @ExcelProperty("预期结果")
    @ColumnWidth(30)
    private String expectedResult;

    @ExcelProperty("优先级(1低2中3高4紧急)")
    @ColumnWidth(18)
    private String priority;

    @ExcelProperty("类型(1功能2性能3接口4UI)")
    @ColumnWidth(18)
    private String caseType;

    @ExcelProperty("状态(1草稿2待评审3已通过4已废弃)")
    @ColumnWidth(22)
    private String status;

    @ExcelProperty("标签")
    @ColumnWidth(15)
    private String tags;
}
