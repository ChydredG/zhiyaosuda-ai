package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.contract.catalog.ReviewedChapter;
import java.util.ArrayList;
import java.util.List;

/** 只接收测试集的候选章节和合成问题，预期答案留在评测端。 */
public final class FaqGateReplay {
    public static void main(String[] args) throws Exception {
        ObjectMapper json = new ObjectMapper();
        List<String> accepted = new ArrayList<>();
        for (JsonNode row : json.readTree(System.in)) {
            String code = row.path("code").asText();
            ReviewedChapter.Query query = ReviewedChapter.FAQ.contains(code)
                    ? ReferenceService.parse(code,row.path("text").asText(),null) : null;
            accepted.add(query == null ? "NONE" : query.section);
        }
        System.out.println(json.writeValueAsString(accepted));
    }
}
