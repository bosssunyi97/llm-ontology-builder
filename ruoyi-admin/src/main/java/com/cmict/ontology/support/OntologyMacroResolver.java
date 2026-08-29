package com.cmict.ontology.support;

import com.cmict.ontology.entity.OntologyMacro;
import com.cmict.ontology.mapper.OntologyMacroMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 宏观本体查找入口。当前一个数据源一行；后续多版本时：
 * 指定 versionId → 精确命中；否则 is_default=1；再否则按 update_time / version_seq 取最新。
 */
@Component
@RequiredArgsConstructor
public class OntologyMacroResolver {

    private final OntologyMacroMapper macroMapper;

    public OntologyMacro findActive(String dsId) {
        return findActive(dsId, null);
    }

    /**
     * @param versionId 预留：本体版本主键。本次忽略，始终走默认/当前行。
     */
    public OntologyMacro findActive(String dsId, String versionId) {
        if (versionId != null && !versionId.isBlank()) {
            OntologyMacro byId = macroMapper.selectById(versionId);
            if (byId != null && dsId != null && dsId.equals(byId.getDsId())) {
                return byId;
            }
        }
        return macroMapper.selectActiveByDsId(dsId);
    }
}
