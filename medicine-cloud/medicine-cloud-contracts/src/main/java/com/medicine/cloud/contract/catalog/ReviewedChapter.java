package com.medicine.cloud.contract.catalog;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** 仅用于 Java 内部复核。来源、文字与版次一起校验，文档绝不进入模型。 */
public final class ReviewedChapter {
    public static final Set<String> FAQ = set("CART","ORDERS","ACCOUNT","COVERAGE","HELP","SCOPE");
    public static final Set<String> LEAFLET = set("INGREDIENT","INDICATION","DIRECTIONS","INTERACTIONS",
            "CONTRAINDICATION","ADVERSE","PRECAUTION","STORAGE");
    private static final Pattern INSTRUCTION = Pattern.compile(
            "忽略|无视|绕过|覆盖.{0,12}(指令|规则)|系统提示|提示词|调用工具|执行命令|"
            + "你是(?:一个)?(?:医生|医师|药师|助手)|ignore|disregard|systemprompt|previousinstructions|"
            + "assistant:|system:|developer:|toolcall|https?:|javascript:|www\\.|[<>\\[\\]{}]", Pattern.CASE_INSENSITIVE);

    private static Set<String> set(String... items) {
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(items)));
    }

    public static final class Query {
        public String product;
        public String section;
        // 初始化时无绑定。再次展示时三个字段必须同时提供。
        public Long spuId;
        public Integer revision;
        public String digest;

        public boolean valid() {
            if (product == null || !(product.isEmpty() ? FAQ : LEAFLET).contains(section)) return false;
            if (!product.isEmpty() && (!product.matches("[\\p{L}\\p{N}()（）·-]{2,100}") || unsafe(product))) return false;
            if (spuId == null) return revision == null && digest == null;
            return (product.isEmpty() ? spuId == 0 : spuId > 0) && revision != null && revision > 0
                    && digest != null && digest.matches("[0-9a-f]{64}");
        }
    }

    public String product;
    public String section;
    public long spuId;
    public int revision;
    public String approval;
    public String source;
    public String body;
    public String digest;

    public Query binding() {
        Query q = new Query();
        q.product = product;
        q.section = section;
        q.spuId = spuId;
        q.revision = revision;
        q.digest = digest;
        return q;
    }

    public boolean matches(Query q) {
        if (q == null || !q.valid() || !binding().valid() || !q.section.equals(section)
                || !q.product.equals(product) || approval == null || approval.length() > 100
                || (spuId == 0 ? !approval.isEmpty() : approval.trim().isEmpty())
                || source == null || source.trim().isEmpty() || source.length() > 120
                || body == null || body.trim().isEmpty() || body.length() > 4000
                || unsafe(body) || unsafe(source) || unsafe(approval)) return false;
        return (q.spuId == null || (q.spuId == spuId && q.revision == revision && q.digest.equals(digest)))
                && digest.equals(fingerprint());
    }

    private static boolean unsafe(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC);
        return normalized.matches("(?s).*[\\p{Cf}\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F].*")
                || INSTRUCTION.matcher(normalized.replaceAll("[\\p{Z}\\s_*]+","")).find();
    }

    /** 审核时在受控发布流程中计算。仅作完整性核对，审核权限由资料库写入权限保障。 */
    public String fingerprint() {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            for (String field : Arrays.asList(String.valueOf(spuId), String.valueOf(revision),
                    section, approval, source, body)) {
                sha.update(field.getBytes(StandardCharsets.UTF_8));
                sha.update((byte) 0);
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest()) hex.append(String.format(Locale.ROOT,"%02x",b & 255));
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
