package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiDrugSearchResponse {
    private boolean available;
    private List<AiDrugSearchRecord> records = new ArrayList<AiDrugSearchRecord>();
    private String error;
}
