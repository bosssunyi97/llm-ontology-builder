package com.cmict.ontology.app.support;

import cn.hutool.core.util.StrUtil;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.ontology.app.config.OntologyAppProperties;
import com.cmict.ontology.entity.OntologyMacro;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;

@Component
public class OntologyAppTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OntologyAppProperties properties;

    public OntologyAppTokenService(OntologyAppProperties properties) {
        this.properties = properties;
    }

    public String createToken(String dsId) {
        if (StrUtil.isBlank(dsId)) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        byte[] nonce = new byte[16];
        RANDOM.nextBytes(nonce);
        return dsId + "." + HexFormat.of().formatHex(nonce);
    }

    /**
     * 兼容尚未落库的旧凭证：历史上由 dsId + 发布时间 HMAC 签发。
     * 仅用于首次读取时迁入 connector_token，不再用于轮换。
     */
    public String legacyToken(OntologyMacro macro) {
        if (macro == null || StrUtil.isBlank(macro.getDsId()) || macro.getPublishTime() == null) {
            return null;
        }
        return macro.getDsId() + "." + sign(macro.getDsId(), macro.getPublishTime().getTime());
    }

    public String requireDsId(String authorization, String bodyDsId) {
        String token = extractToken(authorization);
        int dot = token.lastIndexOf('.');
        if (dot <= 0 || dot == token.length() - 1) {
            throw new ParamErrorException("连接器凭证格式错误");
        }
        String dsId = token.substring(0, dot);
        if (StrUtil.isNotBlank(bodyDsId) && !dsId.equals(bodyDsId)) {
            throw new ParamErrorException("连接器凭证与数据源不匹配");
        }
        return dsId;
    }

    public void verify(OntologyMacro macro, String authorization) {
        String token = extractToken(authorization);
        String expected = macro.getConnectorToken();
        if (StrUtil.isBlank(expected)) {
            expected = legacyToken(macro);
        }
        if (StrUtil.isBlank(expected) || !expected.equals(token)) {
            throw new ParamErrorException("连接器凭证无效或已失效，请使用最新凭证重新生成连接器");
        }
    }

    private String extractToken(String authorization) {
        if (StrUtil.isBlank(authorization)) {
            throw new ParamErrorException("缺少连接器凭证");
        }
        String value = authorization.trim();
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            value = value.substring(7).trim();
        }
        if (StrUtil.isBlank(value)) {
            throw new ParamErrorException("缺少连接器凭证");
        }
        return value;
    }

    private String sign(String dsId, long publishTime) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getTokenSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal((dsId + "|" + publishTime).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("签发连接器凭证失败", e);
        }
    }
}
