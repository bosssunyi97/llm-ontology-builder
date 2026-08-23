package com.cmict.ontology.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ontology.app")
public class OntologyAppProperties {

    /** 连接器 token 签名密钥 */
    private String tokenSecret = "OntologyApp@2026";
    /** 单次批量拉取对象上限 */
    private int maxObjects = 10;
    /** 默认返回行数 */
    private int defaultMaxRows = 200;
    /** 行数硬顶 */
    private int hardMaxRows = 1000;

    public String getTokenSecret() {
        return tokenSecret;
    }

    public void setTokenSecret(String tokenSecret) {
        this.tokenSecret = tokenSecret;
    }

    public int getMaxObjects() {
        return maxObjects;
    }

    public void setMaxObjects(int maxObjects) {
        this.maxObjects = maxObjects;
    }

    public int getDefaultMaxRows() {
        return defaultMaxRows;
    }

    public void setDefaultMaxRows(int defaultMaxRows) {
        this.defaultMaxRows = defaultMaxRows;
    }

    public int getHardMaxRows() {
        return hardMaxRows;
    }

    public void setHardMaxRows(int hardMaxRows) {
        this.hardMaxRows = hardMaxRows;
    }
}
