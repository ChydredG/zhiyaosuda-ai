package com.medicine.cloud.catalog.vo;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

@Data
public class AiDrugSearchRequest {
    @NotEmpty
    @Size(max = 10)
    private List<@NotBlank @Size(max = 100) String> terms;

    @Min(1)
    @Max(10)
    private Integer limit = 5;
}
