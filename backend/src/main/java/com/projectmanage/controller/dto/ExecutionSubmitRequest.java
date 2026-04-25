package com.projectmanage.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ExecutionSubmitRequest {

    @NotNull(message = "caseId不能为空")
    private Long caseId;

    @NotNull(message = "result不能为空")
    @Min(value = 0, message = "result取值非法")
    @Max(value = 4, message = "result取值非法")
    private Integer result;

    private String actualResult;

    private String remark;

    private Integer duration;
}
