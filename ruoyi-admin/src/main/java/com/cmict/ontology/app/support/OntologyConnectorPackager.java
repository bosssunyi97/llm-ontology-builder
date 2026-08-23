package com.cmict.ontology.app.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.ontology.entity.OntologyMacro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class OntologyConnectorPackager {

    private OntologyConnectorPackager() {
    }

    public static byte[] zip(OntologyMacro macro, String dsName, String token, String publicBaseUrl) {
        String slug = slug(macro);
        String skillDir = "skills/ontology-" + slug;
        String base = trimSlash(publicBaseUrl);
        String skillMd = renderSkill(macro, dsName, slug, base);
        String macroMd = OntologyMacroMarkdownRenderer.render(macro, dsName);
        String mcpJson = renderMcpJson(slug, base, token);
        String readme = renderReadme(macro, dsName, slug, base, token);

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(bos, StandardCharsets.UTF_8)) {
            put(zos, "README.md", readme);
            put(zos, skillDir + "/SKILL.md", skillMd);
            put(zos, skillDir + "/references/ontology-macro.md", macroMd);
            put(zos, "mcp/mcp.json", mcpJson);
            zos.finish();
            return bos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("打包连接器失败", e);
        }
    }

    public static String fileName(OntologyMacro macro) {
        String name = StrUtil.blankToDefault(macro.getOntologyName(), "ontology");
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        return name + "-connector.zip";
    }

    public static String slug(OntologyMacro macro) {
        String fromMeta = null;
        if (StrUtil.isNotBlank(macro.getOntologyJson())) {
            JSONObject root = JSONUtil.parseObj(macro.getOntologyJson());
            JSONObject metadata = root.getJSONObject("metadata");
            if (metadata != null) {
                fromMeta = metadata.getStr("id");
            }
        }
        String raw = firstNonBlank(fromMeta, macro.getDsId(), "ds");
        String slug = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-");
        slug = slug.replaceAll("^-+|-+$", "");
        if (slug.length() > 32) {
            slug = slug.substring(0, 32);
        }
        return StrUtil.blankToDefault(slug, "ds");
    }

    private static void put(ZipOutputStream zos, String path, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(path));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String renderSkill(OntologyMacro macro, String dsName, String slug, String base) {
        String name = StrUtil.blankToDefault(macro.getOntologyName(), "已发布本体");
        return """
                ---
                name: ontology-%s
                description: >
                  查询「%s」业务库。当用户问该库的统计、明细、趋势或名单时使用。
                  先读宏观对象再经 MCP/HTTP 拉取字段明细，只允许执行只读 SQL。
                ---

                # %s

                数据源：%s（dsId=`%s`）

                ## 何时使用

                用户问题涉及本业务库中的对象、统计、趋势、名单或明细时启用本 Skill。

                ## 强制流程

                1. 阅读 [references/ontology-macro.md](references/ontology-macro.md)，选出本题要用的 `objectId`
                2. 调用 `get_objects`，传入 `dsId` 与 `objectCodes`（最多 10 个）
                3. **只使用返回明细里的表名和列名** 写 SELECT
                4. Join 优先走宏观关系里的 `grounding`
                5. 调用 `execute_sql` 执行查询
                6. 根据行数据回答用户，不要编造数字

                ## MCP / HTTP 方法

                平台托管，凭证已写在 `mcp/mcp.json`。

                ### get_objects

                - HTTP：`POST %s/ontology/app/objects`
                - 入参：`{"dsId":"%s","objectCodes":["CaseEvent"]}`
                - 返回：对象级本体（字段、口径、主表、关联）

                ### execute_sql

                - HTTP：`POST %s/ontology/app/sql`
                - 入参：`{"dsId":"%s","sql":"SELECT ...","maxRows":200}`
                - 仅允许单条 SELECT / WITH，表必须在本体内

                Header：`Authorization: Bearer <connectorToken>`
                """.formatted(slug, name, name,
                StrUtil.blankToDefault(dsName, macro.getDsId()), macro.getDsId(),
                base, macro.getDsId(), base, macro.getDsId());
    }

    private static String renderMcpJson(String slug, String base, String token) {
        JSONObject headers = new JSONObject(true);
        headers.set("Authorization", "Bearer " + token);
        JSONObject server = new JSONObject(true);
        server.set("url", base + "/ontology/app/mcp");
        server.set("headers", headers);
        JSONObject servers = new JSONObject(true);
        servers.set("ontology-" + slug, server);

        JSONObject getObjects = new JSONObject(true);
        getObjects.set("method", "POST");
        getObjects.set("url", base + "/ontology/app/objects");
        JSONObject executeSql = new JSONObject(true);
        executeSql.set("method", "POST");
        executeSql.set("url", base + "/ontology/app/sql");
        JSONObject httpTools = new JSONObject(true);
        httpTools.set("get_objects", getObjects);
        httpTools.set("execute_sql", executeSql);

        JSONObject root = new JSONObject(true);
        root.set("mcpServers", servers);
        root.set("httpTools", httpTools);
        return JSONUtil.toJsonPrettyStr(root) + "\n";
    }

    private static String renderReadme(OntologyMacro macro, String dsName, String slug, String base, String token) {
        return """
                # %s 连接器

                把已发布本体接到 FastGPT / Cursor / WorkBuddy 等 Agent。

                - 数据源：%s
                - dsId：`%s`
                - 平台地址：%s

                ## 包内文件

                - `skills/ontology-%s/SKILL.md`：何时用、调用顺序、方法说明
                - `skills/ontology-%s/references/ontology-macro.md`：宏观对象说明书
                - `mcp/mcp.json`：MCP 与 HTTP 工具配置（含凭证）

                ## Cursor

                1. 将 `skills/ontology-%s/` 放到项目 `.cursor/skills/` 或个人 skills 目录
                2. 将 `mcp/mcp.json` 中的 `mcpServers` 合并进 Cursor MCP 配置
                3. 用业务问题验证：先选对象，再出 SQL，再出结论

                ## FastGPT / 其他 HTTP Agent

                1. 把两个 MD 做成知识库或 System Prompt
                2. 配置两个 HTTP 工具：
                   - `POST %s/ontology/app/objects`
                   - `POST %s/ontology/app/sql`
                3. Header：`Authorization: Bearer <mcp.json 中的 token>`
                4. 编排顺序：选对象 → get_objects → 写 SQL → execute_sql

                ## 注意

                - 取消发布或重新发布后，请重新下载本包，旧凭证会失效
                - 若平台地址不对，只需改 `mcp.json` 里的 url
                - 不要把平台管理员账号写进 Agent 配置
                """.formatted(
                StrUtil.blankToDefault(macro.getOntologyName(), "已发布本体"),
                StrUtil.blankToDefault(dsName, macro.getDsId()),
                macro.getDsId(),
                base,
                slug, slug, slug,
                base, base);
    }

    private static String trimSlash(String url) {
        if (StrUtil.isBlank(url)) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return "";
    }
}
