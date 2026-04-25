package com.projectmanage.controller.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class RequirementBindCasesRequest {

    @NotEmpty(message = "caseIds不能为空")
    private List<Long> caseIds;
}
