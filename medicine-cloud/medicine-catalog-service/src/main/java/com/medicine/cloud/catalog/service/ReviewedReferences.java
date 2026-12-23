package com.medicine.cloud.catalog.service;

import com.medicine.cloud.contract.catalog.ReviewedChapter;
import com.medicine.cloud.contract.catalog.ReviewedChapter.Query;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public final class ReviewedReferences {
    private static final String CURRENT =
            "SELECT c.* FROM ai_reference_release r JOIN ai_reference_chapter c "
            + "ON c.spu_id=r.spu_id AND c.revision=r.current_version "
            + "WHERE c.section=? AND c.review_state='APPROVED' AND c.reviewed_at<=UTC_TIMESTAMP(3) "
            + "AND TRIM(c.reviewer_ref)<>'' AND c.valid_from<=UTC_TIMESTAMP(3) AND c.valid_until>UTC_TIMESTAMP(3) ";
    private static final String PRODUCT =
            "AND c.spu_id=(SELECT IF(COUNT(*)=1,MIN(s.id),NULL) FROM drug_spu s "
            + "WHERE s.deleted=0 AND s.status='ON_SALE' AND s.otc_type IN ('OTC_A','OTC_B') "
            + "AND (BINARY s.generic_name=BINARY ? OR BINARY s.trade_name=BINARY ?)) "
            + "AND EXISTS (SELECT 1 FROM drug_spu s WHERE s.id=c.spu_id "
            + "AND BINARY s.approval_number=BINARY c.approval_number)";
    private final JdbcTemplate db;

    public ReviewedReferences(JdbcTemplate db) { this.db = db; }

    public List<ReviewedChapter> read(List<Query> queries) {
        if (queries == null || queries.size() > 100) return Collections.emptyList();
        // 按批次去重，同一个问题在本次历史页中复用；不跨请求保留正文。
        Map<List<Object>, ReviewedChapter> checked = new HashMap<>();
        List<ReviewedChapter> result = new ArrayList<>();
        for (Query q : queries) {
            if (q == null || !q.valid()) {
                result.add(null);
                continue;
            }
            List<Object> key = Arrays.asList(q.product, q.section);
            if (!checked.containsKey(key)) checked.put(key, current(q));
            ReviewedChapter chapter = checked.get(key);
            result.add(chapter != null && chapter.matches(q) ? chapter : null);
        }
        return result;
    }

    private ReviewedChapter current(Query q) {
        boolean faq = q.product.isEmpty();
        String sql = CURRENT + (faq ? "AND c.spu_id=0" : PRODUCT);
        Object[] args = faq ? new Object[]{q.section} : new Object[]{q.section,q.product,q.product};
        List<ReviewedChapter> rows = db.query(sql, (rs,i) -> {
            ReviewedChapter value = new ReviewedChapter();
            value.product = q.product;
            value.section = rs.getString("section");
            value.spuId = rs.getLong("spu_id");
            value.revision = rs.getInt("revision");
            value.approval = rs.getString("approval_number");
            value.source = rs.getString("source_label");
            value.body = rs.getString("body");
            value.digest = rs.getString("reviewed_digest");
            return value;
        }, args);
        return rows.size() == 1 ? rows.get(0) : null;
    }
}
