package com.cmict.ontology.service.impl;

import cn.hutool.core.util.StrUtil;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.ontology.entity.OntologyBuildMaterial;
import com.cmict.ontology.entity.OntologyChatSession;
import com.cmict.ontology.mapper.OntologyBuildMaterialMapper;
import com.cmict.ontology.mapper.OntologyChatSessionMapper;
import com.cmict.ontology.model.vo.OntologyBuildMaterialVO;
import com.cmict.ontology.service.IOntologyChatTraceService;
import com.cmict.ontology.service.IOntologyMaterialService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyMaterialServiceImpl implements IOntologyMaterialService {

    public static final int MAX_FILES = 5;
    public static final long MAX_BYTES = 2L * 1024 * 1024;
    public static final int MAX_TEXT_CHARS = 200_000;

    private static final Set<String> ALLOWED_EXT = Set.of(
            "java", "ts", "js", "json", "yml", "yaml", "md", "txt", "xml", "sql", "properties"
    );

    private final OntologyBuildMaterialMapper materialMapper;
    private final OntologyChatSessionMapper sessionMapper;
    private final IOntologyChatTraceService chatTraceService;
    private final IDataSourceService dataSourceService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OntologyBuildMaterialVO upload(String dsId, MultipartFile file) {
        validateDs(dsId);
        if (file == null || file.isEmpty()) {
            throw new ParamErrorException("请选择要上传的文件");
        }
        String fileName = StrUtil.blankToDefault(file.getOriginalFilename(), "unnamed");
        String ext = extOf(fileName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new ParamErrorException("暂不支持该文件类型，请上传代码、Markdown 或纯文本（如 .java / .md / .txt）");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ParamErrorException("单个文件不能超过 2MB");
        }
        if (materialMapper.countByDsId(dsId) >= MAX_FILES) {
            throw new ParamErrorException("最多上传 " + MAX_FILES + " 个文件");
        }

        String text = extractText(file);
        if (StrUtil.isBlank(text)) {
            throw new ParamErrorException("未能从文件中抽出文本");
        }
        if (text.length() > MAX_TEXT_CHARS) {
            text = text.substring(0, MAX_TEXT_CHARS);
        }

        chatTraceService.ensureSession(dsId, null);
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);

        OntologyBuildMaterial row = new OntologyBuildMaterial();
        row.createDefaultInfo();
        row.setDsId(dsId);
        row.setSessionId(session == null ? null : session.getId());
        row.setFileName(fileName);
        row.setContentType(file.getContentType());
        row.setFileSize(file.getSize());
        row.setExtractedText(text);
        row.setCreateTime(new Date());
        materialMapper.insert(row);
        invalidateBrief(session);
        return toVo(row);
    }

    @Override
    public List<OntologyBuildMaterialVO> list(String dsId) {
        validateDs(dsId);
        return listEntities(dsId).stream().map(this::toVo).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(String dsId, String id) {
        validateDs(dsId);
        if (StrUtil.isBlank(id)) {
            throw new ParamErrorException("文件ID不能为空");
        }
        int n = materialMapper.logicDelete(id, dsId);
        if (n > 0) {
            invalidateBrief(sessionMapper.selectByDsId(dsId));
        }
        return n > 0;
    }

    @Override
    public List<OntologyBuildMaterial> listEntities(String dsId) {
        return materialMapper.listByDsId(dsId);
    }

    private void invalidateBrief(OntologyChatSession session) {
        if (session == null) {
            return;
        }
        session.setMaterialDigest("");
        session.setSupplementBrief("");
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);
    }

    private void validateDs(String dsId) {
        if (StrUtil.isBlank(dsId)) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        if (dataSourceService.getById(dsId) == null) {
            throw new ParamErrorException("数据源不存在");
        }
    }

    static String extractText(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            String utf8 = new String(bytes, StandardCharsets.UTF_8);
            if (looksLikeMoJibake(utf8)) {
                return new String(bytes, Charset.forName("GBK"));
            }
            return utf8;
        } catch (Exception e) {
            throw new ParamErrorException("读取文件失败：" + e.getMessage());
        }
    }

    private static boolean looksLikeMoJibake(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        int replacement = 0;
        int sample = Math.min(text.length(), 4000);
        for (int i = 0; i < sample; i++) {
            if (text.charAt(i) == '\uFFFD') {
                replacement++;
            }
        }
        return replacement > 8;
    }

    private static String extOf(String fileName) {
        int idx = fileName.lastIndexOf('.');
        if (idx < 0 || idx == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private OntologyBuildMaterialVO toVo(OntologyBuildMaterial row) {
        OntologyBuildMaterialVO vo = new OntologyBuildMaterialVO();
        vo.setId(row.getId());
        vo.setFileName(row.getFileName());
        vo.setContentType(row.getContentType());
        vo.setFileSize(row.getFileSize());
        String text = StrUtil.nullToEmpty(row.getExtractedText());
        vo.setTextChars(text.length());
        vo.setPreview(text.length() > 80 ? text.substring(0, 80) + "..." : text);
        vo.setCreateTime(row.getCreateTime());
        return vo;
    }
}
