package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSpuCategoriesDTO {

    @NotEmpty(message = "请至少选择一个药品分类")
    private List<@NotNull(message = "药品分类不能为空") Long> categoryIds;
}
