<template>
  <div class="ontology-generate">
    <!-- 顶部工具条 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <span class="toolbar-label">数据源</span>
        <el-select
          v-model="dsId"
          placeholder="请选择数据源"
          filterable
          clearable
          size="small"
          style="width: 240px"
          @change="handleDsChange"
        >
          <el-option
            v-for="ds in dataSourceList"
            :key="ds.id"
            :label="ds.dsName"
            :value="ds.id"
          />
        </el-select>

        <span class="toolbar-label">模型</span>
        <el-select
          v-model="modelId"
          placeholder="选择 LLM 模型"
          clearable
          size="small"
          style="width: 220px"
        >
          <el-option
            v-for="m in modelList"
            :key="m.id"
            :label="m.modelName + (m.isDefault === 1 ? ' [默认]' : '')"
            :value="m.id"
          />
        </el-select>

        <el-tag :type="statusTagType" size="small" effect="plain">{{ statusLabel }}</el-tag>
      </div>

      <div class="toolbar-right">
        <el-button
          v-if="hasOntology"
          type="danger"
          size="small"
          plain
          icon="el-icon-delete"
          :loading="deleting"
          @click="handleDeleteOntology"
        >删除本体</el-button>
        <el-button
          v-if="generateSuccess"
          type="success"
          size="small"
          icon="el-icon-view"
          @click="goPreview"
        >去预览</el-button>
      </div>
    </div>

    <!-- 消息 / 步骤区 -->
    <div ref="messageArea" class="message-area">
      <div v-if="!dsId" class="empty-hint">
        <i class="el-icon-connection" />
        <p>请选择数据源开始本体构建</p>
      </div>

      <template v-else>
        <!-- 系统消息 -->
        <div
          v-for="(msg, idx) in systemMessages"
          :key="'sys-' + idx"
          class="sys-message"
        >
          <i class="el-icon-info" />
          <span>{{ msg }}</span>
        </div>

        <!-- 分析助手气泡 -->
        <div
          v-if="showAnalyzeBubble"
          class="assistant-row"
        >
          <div class="assistant-avatar">
            <i class="el-icon-cpu" />
          </div>
          <div class="assistant-bubble">
            <div class="bubble-label">Schema 分析</div>

            <!-- 思考块 -->
            <div
              v-if="analyzeThinking || (analyzing && !analyzeContent)"
              class="thinking-block"
            >
              <div
                class="thinking-header"
                @click="toggleAnalyzeThinking"
              >
                <i
                  :class="analyzeThinkingCollapsed ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"
                  class="thinking-arrow"
                />
                <span class="thinking-title">
                  {{ analyzing ? '思考中…' : '深度思考' }}
                </span>
                <i v-if="analyzing" class="el-icon-loading thinking-loading" />
              </div>
              <div
                v-show="!analyzeThinkingCollapsed"
                class="thinking-body"
              >
                <pre class="thinking-text">{{ analyzeThinking }}<span v-if="analyzing" class="cursor-blink">▍</span></pre>
              </div>
            </div>

            <!-- 回答 -->
            <div v-if="analyzeContent" class="answer-block">
              <MarkdownRenderer :text="analyzeContent" />
            </div>

            <div
              v-if="analyzing && !analyzeThinking && !analyzeContent"
              class="typing-hint"
            >
              <i class="el-icon-loading" /> 正在分析 Schema…
            </div>
          </div>
        </div>

        <!-- 生成步骤卡片 -->
        <div
          v-for="step in steps"
          :key="step.id"
          class="assistant-row step-row"
        >
          <div class="assistant-avatar step-avatar">
            <i class="el-icon-s-operation" />
          </div>
          <div
            class="assistant-bubble step-card"
            :class="'step-' + step.status"
          >
            <div class="step-header" @click="toggleStep(step)">
              <div class="step-title-row">
                <i
                  :class="step.collapsed ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"
                  class="step-arrow"
                />
                <span class="step-title">{{ step.title || step.id }}</span>
                <el-tag
                  :type="stepStatusType(step.status)"
                  size="mini"
                  effect="dark"
                >{{ stepStatusLabel(step.status) }}</el-tag>
              </div>
            </div>

            <div v-show="!step.collapsed" class="step-body">
              <!-- 步骤思考 -->
              <div
                v-if="step.thinking"
                class="thinking-block"
              >
                <div
                  class="thinking-header"
                  @click.stop="toggleStepThinking(step)"
                >
                  <i
                    :class="step.thinkingCollapsed ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"
                    class="thinking-arrow"
                  />
                  <span class="thinking-title">
                    {{ step.status === 'running' ? '思考中…' : '深度思考' }}
                  </span>
                </div>
                <div
                  v-show="!step.thinkingCollapsed"
                  class="thinking-body"
                >
                  <pre class="thinking-text">{{ step.thinking }}<span v-if="step.status === 'running'" class="cursor-blink">▍</span></pre>
                </div>
              </div>

              <!-- Planner 任务子列表 -->
              <div v-if="step.tasks && step.tasks.length" class="task-list">
                <div class="task-list-title">拆分任务 ({{ step.tasks.length }})</div>
                <div
                  v-for="(task, ti) in step.tasks"
                  :key="ti"
                  class="task-item"
                >
                  <span class="task-index">{{ ti + 1 }}</span>
                  <div class="task-info">
                    <div class="task-name">{{ taskTitle(task) }}</div>
                    <div v-if="task.description || task.desc" class="task-desc">
                      {{ task.description || task.desc }}
                    </div>
                    <div v-if="taskTables(task).length" class="task-tables">
                      <el-tag
                        v-for="t in taskTables(task)"
                        :key="t"
                        size="mini"
                        type="info"
                        effect="plain"
                      >{{ t }}</el-tag>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 步骤输出 -->
              <div v-if="step.content" class="answer-block">
                <MarkdownRenderer :text="step.content" />
              </div>

              <!-- 结果摘要（小字） -->
              <div v-if="step.resultSummary" class="step-result">
                <span class="result-label">结果摘要</span>
                <pre class="result-text">{{ step.resultSummary }}</pre>
              </div>
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- 底部操作区 -->
    <div class="footer-bar">
      <div class="footer-main">
        <el-input
          v-model="supplement"
          class="supplement-input"
          type="textarea"
          :rows="2"
          :disabled="!dsId || analyzing || generating"
          :placeholder="dsId ? '可选：补充业务背景、口径；也可上传枚举类或开发文档' : '请先选择数据源'"
          resize="none"
        />
        <div class="file-row">
          <el-upload
            class="file-upload"
            :show-file-list="false"
            :disabled="!dsId || analyzing || generating || materials.length >= 5"
            :http-request="uploadMaterial"
            accept=".java,.ts,.js,.json,.yml,.yaml,.md,.txt,.xml,.sql,.properties"
          >
            <el-button
              size="mini"
              icon="el-icon-upload2"
              :disabled="!dsId || analyzing || generating || materials.length >= 5"
            >上传文件</el-button>
          </el-upload>
          <span class="file-hint">代码 / Markdown / 文本，最多 5 个，单个 2MB</span>
          <el-tag
            v-for="f in materials"
            :key="f.id"
            size="mini"
            closable
            :disable-transitions="true"
            @close="removeMaterial(f)"
          >{{ f.fileName }}</el-tag>
        </div>
      </div>
      <div class="footer-buttons">
        <el-tooltip
          content="请先完成数据源 Schema 抽取"
          :disabled="schemaReady || !dsId || analyzing || generating"
          placement="top"
        >
          <span>
            <el-button
              type="success"
              :disabled="!canAnalyze"
              :loading="analyzing"
              @click="handleAnalyze"
            >先分析</el-button>
          </span>
        </el-tooltip>
        <el-tooltip
          :content="generateDisabledReason"
          :disabled="canGenerate"
          placement="top"
        >
          <span>
            <el-button
              type="primary"
              :disabled="!canGenerate"
              :loading="generating"
              @click="handleGenerate"
            >确认生成本体</el-button>
          </span>
        </el-tooltip>
      </div>
    </div>

    <ScopePickerDialog
      :visible.sync="pickerVisible"
      title="选择要分析的表"
      confirm-text="开始分析"
      :namespace-label="namespaceLabel"
      :namespaces="inventoryNamespaces"
      :tables="inventoryTables"
      :loading="inventoryLoading"
      :default-select-all="true"
      :default-check-all-namespaces="true"
      :enable-materials="true"
      :materials="materials"
      :materials-busy="materialBusy"
      @upload-material="uploadMaterial"
      @remove-material="removeMaterial"
      @confirm="onAnalyzeScopeConfirm"
    />
  </div>
</template>

<script>
import MarkdownRenderer from "@/components/MarkdownRenderer";
import ScopePickerDialog from "@/components/ScopePickerDialog/index.vue";
import { resolveDsRouteContext, saveDsRouteContext, goOntologyPage } from "@/utils/dsRouteContext";
import { dataSourceList } from "@/views/metricsplatform/indicator/api";
import { modelConfigList } from "@/views/model/config/api";
import {
  getSchemaReady,
  ontologyExists,
  deleteOntology,
  analyzeStream,
  generateStream,
  getBuildSession,
  getBuildInventory,
  uploadBuildMaterial,
  deleteBuildMaterial
} from "./api";

export default {
  name: "OntologyGenerate",
  components: { MarkdownRenderer, ScopePickerDialog },
  data() {
    return {
      dataSourceList: [],
      modelList: [],
      dsId: null,
      modelId: null,

      schemaReady: false,
      hasOntology: false,
      loadingStatus: false,

      systemMessages: [],
      analyzeThinking: "",
      analyzeContent: "",
      analyzeThinkingCollapsed: true,
      analyzeDone: false,
      analyzing: false,

      steps: [],
      stepMap: {},

      supplement: "",
      materials: [],
      materialBusy: false,
      generating: false,
      generateSuccess: false,
      deleting: false,
      pickerVisible: false,
      inventoryLoading: false,
      inventoryNamespaces: [],
      inventoryTables: [],
      namespaceLabel: "数据库",
      selectedTables: []
    };
  },
  computed: {
    showAnalyzeBubble() {
      return this.analyzing || this.analyzeThinking || this.analyzeContent;
    },
    statusLabel() {
      if (!this.dsId) return "未选择";
      if (this.hasOntology) return "已有本体";
      if (this.schemaReady) return "可生成";
      return "未抽取";
    },
    statusTagType() {
      if (this.hasOntology) return "success";
      if (this.schemaReady) return "";
      return "info";
    },
    canAnalyze() {
      return !!this.dsId && !!this.modelId && this.schemaReady && !this.analyzing && !this.generating;
    },
    canGenerate() {
      return !!this.dsId && !!this.modelId && this.analyzeDone && !this.hasOntology && !this.generating;
    },
    generateDisabledReason() {
      if (!this.dsId) return "请先选择数据源";
      if (!this.modelId) return "请先选择模型";
      if (this.hasOntology) return "已有本体，请先删除后再生成";
      if (!this.analyzeDone) return "请先完成分析";
      if (this.generating) return "正在生成中…";
      return "";
    }
  },
  created() {
    this.loadDataSources();
    this.loadModels();
    this.applyRouteDs(true);
  },
  activated() {
    this.applyRouteDs(false);
  },
  methods: {
    async loadDataSources() {
      try {
        const res = await dataSourceList();
        if (res && res.code === 200) {
          this.dataSourceList = res.data || [];
        }
      } catch (e) {
        console.error("加载数据源失败", e);
      }
    },

    async loadModels() {
      try {
        const res = await modelConfigList({ modelType: "LLM" });
        if (res && res.code === 200) {
          this.modelList = res.data || [];
          const def = this.modelList.find(m => m.isDefault === 1);
          if (def && !this.modelId) this.modelId = def.id;
        }
      } catch (e) {
        console.error("加载模型失败", e);
      }
    },

    applyRouteDs(force) {
      const ctx = resolveDsRouteContext(this);
      if (!ctx.dsId) return;
      const nextId = Number(ctx.dsId) || ctx.dsId;
      if (!force && String(nextId) === String(this.dsId)) return;
      this.dsId = nextId;
      this.$nextTick(() => this.handleDsChange());
    },
    handleDsChange() {
      this.resetWorkflow();
      if (this.dsId) {
        const ds = (this.dataSourceList || []).find((item) => String(item.id) === String(this.dsId));
        saveDsRouteContext({ dsId: this.dsId, dsName: ds ? ds.dsName : "" });
        this.refreshDsStatus();
        this.loadBuildSession();
      }
    },

    resetWorkflow() {
      this.systemMessages = [];
      this.analyzeThinking = "";
      this.analyzeContent = "";
      this.analyzeThinkingCollapsed = true;
      this.analyzeDone = false;
      this.steps = [];
      this.stepMap = {};
      this.supplement = "";
      this.materials = [];
      this.selectedTables = [];
      this.generateSuccess = false;
    },

    async refreshDsStatus() {
      if (!this.dsId) return;
      this.loadingStatus = true;
      try {
        const [readyRes, existsRes] = await Promise.all([
          getSchemaReady({ dsId: this.dsId }),
          ontologyExists({ dsId: this.dsId })
        ]);
        this.schemaReady = this.parseReady(readyRes);
        this.hasOntology = this.parseExists(existsRes);

        if (!this.schemaReady) {
          this.systemMessages.push("当前数据源尚未完成 Schema 抽取，请先在「数据源扫描」中完成扫描。");
        } else if (this.hasOntology) {
          this.systemMessages.push("该数据源已有本体，如需重新生成请先删除现有本体。");
          this.generateSuccess = true;
        } else {
          this.systemMessages.push("Schema 已就绪，可以开始分析并生成本体。");
        }
      } catch (e) {
        this.$message.error("加载数据源状态失败");
        console.error(e);
      } finally {
        this.loadingStatus = false;
      }
    },

    async loadBuildSession() {
      if (!this.dsId) return;
      try {
        const res = await getBuildSession({ dsId: this.dsId });
        if (!res || res.code !== 200 || !res.data) return;

        const session = res.data;
        if (session.modelId) this.modelId = session.modelId;
        if (session.userNote) this.supplement = session.userNote;
        this.materials = session.materials || [];
        this.selectedTables = this.parseSelectedTables(session.selectedTablesJson);

        if (session.analyzeContent) {
          this.analyzeDone = true;
          this.analyzeThinking = session.analyzeThinking || "";
          this.analyzeContent = session.analyzeContent || "";
          this.analyzeThinkingCollapsed = true;
        }

        if (session.steps && session.steps.length) {
          this.restoreStepsFromSession(session.steps);
        }

        if (session.status === "GENERATED") {
          this.generateSuccess = this.hasOntology;
        }

        this.scrollBottom();
      } catch (e) {
        console.error("恢复构建会话失败", e);
      }
    },

    restoreStepsFromSession(rawSteps) {
      const generateSteps = rawSteps
        .filter(s => s.phase === "generate")
        .sort((a, b) => (a.sortNo || 0) - (b.sortNo || 0));

      this.steps = [];
      this.stepMap = {};

      for (const s of generateSteps) {
        const id = s.stepId || s.id;
        const status = s.status === "failed"
          ? "failed"
          : (s.status === "running" ? "running" : "success");
        const step = {
          id,
          title: s.title || id,
          status,
          thinking: s.thinking || "",
          content: s.content || "",
          tasks: this.parseTasksFromResultJson(s.resultJson),
          resultSummary: this.formatResultSummaryFromJson(s.resultJson),
          collapsed: status !== "running" && status !== "failed",
          thinkingCollapsed: status !== "running"
        };
        this.$set(this.stepMap, id, step);
        this.steps.push(step);
      }
    },

    parseReady(res) {
      if (!res || res.code !== 200) return false;
      const d = res.data;
      if (typeof d === "boolean") return d;
      if (d && typeof d === "object") {
        return !!(d.ready ?? d.value ?? d.result);
      }
      return !!d;
    },

    parseExists(res) {
      if (!res || res.code !== 200) return false;
      const d = res.data;
      if (typeof d === "boolean") return d;
      if (d && typeof d === "object") {
        return !!(d.exists ?? d.value ?? d.result);
      }
      return !!d;
    },

    toggleAnalyzeThinking() {
      if (!this.analyzeThinking && !this.analyzing) return;
      this.analyzeThinkingCollapsed = !this.analyzeThinkingCollapsed;
    },

    toggleStepThinking(step) {
      step.thinkingCollapsed = !step.thinkingCollapsed;
    },

    parseSelectedTables(raw) {
      if (!raw) return [];
      try {
        const arr = typeof raw === "string" ? JSON.parse(raw) : raw;
        if (!Array.isArray(arr)) return [];
        return arr.map(t => ({
          tableSchema: t.tableSchema || t.schema || "",
          tableName: t.tableName || t.table || ""
        })).filter(t => t.tableName);
      } catch (e) {
        return [];
      }
    },

    async handleAnalyze() {
      if (!this.canAnalyze) {
        if (!this.schemaReady) this.$message.warning("请先完成数据源 Schema 抽取");
        return;
      }
      if (this.modelList.length === 0) {
        this.$message.warning("请先在「模型配置」中添加 LLM 模型");
        return;
      }
      this.pickerVisible = true;
      this.inventoryLoading = true;
      try {
        const res = await getBuildInventory({ dsId: this.dsId });
        if (res && res.code === 200 && res.data) {
          this.namespaceLabel = res.data.namespaceLabel || "数据库";
          this.inventoryNamespaces = res.data.namespaces || [];
          this.inventoryTables = res.data.tables || [];
        } else {
          this.$message.error((res && (res.msg || res.message)) || "加载已扫描表失败");
          this.pickerVisible = false;
        }
      } catch (e) {
        this.$message.error("加载已扫描表失败");
        this.pickerVisible = false;
      } finally {
        this.inventoryLoading = false;
      }
    },

    onAnalyzeScopeConfirm(payload) {
      this.selectedTables = (payload && payload.tables) || [];
      this.startAnalyze();
    },

    async startAnalyze() {
      if (!this.selectedTables.length) {
        this.$message.warning("请至少选择一张表");
        return;
      }
      this.analyzing = true;
      this.analyzeThinking = "";
      this.analyzeContent = "";
      this.analyzeDone = false;
      this.analyzeThinkingCollapsed = false;
      this.steps = [];
      this.stepMap = {};
      this.generateSuccess = false;
      this.systemMessages.push("正在分析数据源 Schema，请稍候…");
      this.scrollBottom();

      try {
        await analyzeStream(
          {
            dsId: this.dsId,
            modelId: this.modelId,
            userNote: this.supplement.trim() || undefined,
            tables: this.selectedTables
          },
          (event, payload) => this.handleAnalyzeEvent(event, payload),
          (err) => { throw err; }
        );
      } catch (e) {
        this.$message.error("分析失败：" + (e.message || "未知错误"));
      } finally {
        this.analyzing = false;
        if (this.analyzeDone) {
          this.analyzeThinkingCollapsed = true;
        }
      }
    },

    handleAnalyzeEvent(event, payload) {
      let p = payload;

      if (typeof payload === "string") {
        try {
          p = JSON.parse(payload);
        } catch (e) {
          this.analyzeContent += payload;
          this.scrollBottom();
          return;
        }
      }

      if (!p || typeof p !== "object") {
        const text = payload != null ? String(payload) : "";
        if (text) {
          this.analyzeContent += text;
          this.scrollBottom();
        }
        return;
      }

      const type = p.type || event;

      if (type === "thinking") {
        this.analyzeThinkingCollapsed = false;
        this.analyzeThinking += (p.delta || "");
        this.scrollBottom();
        return;
      }

      if (type === "content") {
        this.analyzeContent += (p.delta || "");
        this.scrollBottom();
        return;
      }

      if (type === "done") {
        // 以服务端最终归一结果为准（含 thinking→content 兜底）
        if (p.thinking != null && String(p.thinking).length) {
          this.analyzeThinking = String(p.thinking);
        }
        if (p.content != null && String(p.content).length) {
          this.analyzeContent = String(p.content);
        } else if (!this.analyzeContent && this.analyzeThinking) {
          this.analyzeContent = this.analyzeThinking;
        }
        if (!this.analyzeContent) {
          this.$message.error("分析未产出回答内容，请提高模型 max_tokens 后重试");
          this.analyzeDone = false;
          return;
        }
        this.analyzeDone = true;
        this.analyzeThinkingCollapsed = true;
        if (p.promotedFromThinking || p.warning) {
          this.systemMessages.push(p.warning || "模型思考占用了输出额度，已将思考内容作为回答展示。");
          this.$message.warning(p.warning || "已将思考内容作为回答展示，建议提高 max_tokens");
        } else {
          this.systemMessages.push("分析完成，可确认生成本体；也可继续补充意见或上传文件后再生成。");
        }
        this.scrollBottom();
        return;
      }

      if (type === "error") {
        const msg = p.message || p.content || "分析失败";
        this.$message.error(msg);
        throw new Error(msg);
      }
    },

    async uploadMaterial(option) {
      if (!this.dsId) {
        this.$message.warning("请先选择数据源");
        return;
      }
      const file = option.file;
      if (!file) return;
      if (this.materials.length >= 5) {
        this.$message.warning("最多上传 5 个文件");
        return;
      }
      this.materialBusy = true;
      try {
        const res = await uploadBuildMaterial(this.dsId, file);
        if (res && res.code === 200 && res.data) {
          this.materials.push(res.data);
          this.$message.success("已上传 " + res.data.fileName);
        }
      } catch (e) {
        this.$message.error((e && e.message) || "上传失败");
      } finally {
        this.materialBusy = false;
      }
    },

    async removeMaterial(file) {
      if (!file || !file.id || this.materialBusy) return;
      this.materialBusy = true;
      try {
        await deleteBuildMaterial(this.dsId, file.id);
        this.materials = this.materials.filter(m => m.id !== file.id);
      } catch (e) {
        this.$message.error("删除文件失败");
      } finally {
        this.materialBusy = false;
      }
    },

    async handleGenerate() {
      if (!this.canGenerate) return;
      if (this.modelList.length === 0) {
        this.$message.warning("请先在「模型配置」中添加 LLM 模型");
        return;
      }

      this.generating = true;
      this.generateSuccess = false;
      this.steps = [];
      this.stepMap = {};
      this.systemMessages.push("开始生成本体，任务将自动拆分并逐步执行…");
      this.scrollBottom();

      try {
        await generateStream(
          {
            dsId: this.dsId,
            modelId: this.modelId,
            userNote: this.supplement.trim() || undefined,
            tables: this.selectedTables.length ? this.selectedTables : undefined
          },
          (event, payload) => this.handleGenerateEvent(event, payload),
          (err) => { throw err; }
        );
      } catch (e) {
        this.$message.error("生成失败：" + (e.message || "未知错误"));
      } finally {
        this.generating = false;
      }
    },

    handleGenerateEvent(event, payload) {
      let p = payload;
      if (typeof payload === "string") {
        try { p = JSON.parse(payload); } catch (e) { p = { message: payload }; }
      }
      if (!p || typeof p !== "object") p = { message: String(payload) };

      const type = p.type || event;
      const stepId = p.stepId || p.id;
      let step = stepId ? this.stepMap[stepId] : null;

      if (type === "step_start") {
        const id = stepId || ("step-" + this.steps.length);
        step = {
          id,
          title: p.title || p.name || id,
          status: "running",
          thinking: "",
          content: "",
          tasks: [],
          resultSummary: "",
          collapsed: false,
          thinkingCollapsed: false
        };
        this.$set(this.stepMap, id, step);
        this.steps.push(step);
        this.scrollBottom();
        return;
      }

      if (type === "step_delta" && step) {
        step.collapsed = false;
        step.thinkingCollapsed = false;
        if (p.thinking) {
          this.$set(step, "thinking", (step.thinking || "") + p.thinking);
        }
        const delta = p.delta || p.content || "";
        if (delta) {
          this.$set(step, "content", (step.content || "") + delta);
        }
        this.applyTasksFromResult(step, p.result);
        this.scrollBottom();
        return;
      }

      if (type === "step_end" && step) {
        step.status = p.status === "failed" ? "failed" : "success";
        step.collapsed = step.status !== "failed";
        step.thinkingCollapsed = true;
        if (p.thinking) this.$set(step, "thinking", (step.thinking || "") + p.thinking);
        if (p.content && !step.content) this.$set(step, "content", p.content);
        this.applyTasksFromResult(step, p.result);
        if (p.result != null) {
          step.resultSummary = this.formatResultSummary(p.result);
        }
        this.scrollBottom();
        return;
      }

      if (type === "error") {
        const msg = p.message || p.content || JSON.stringify(p);
        this.systemMessages.push("错误：" + msg);
        if (step) {
          step.status = "failed";
          step.collapsed = false;
          step.thinkingCollapsed = false;
        }
        this.$message.error(msg);
        return;
      }

      if (type === "done") {
        this.generateSuccess = true;
        this.hasOntology = true;
        this.systemMessages.push("本体生成完成！可前往预览页查看拓扑图。");
        this.scrollBottom();
      }
    },

    applyTasksFromResult(step, result) {
      if (!result) return;
      let tasks = null;
      if (Array.isArray(result.tasks)) tasks = result.tasks;
      else if (typeof result === "string") {
        try {
          const obj = JSON.parse(result);
          if (Array.isArray(obj.tasks)) tasks = obj.tasks;
          else if (Array.isArray(obj)) tasks = obj;
        } catch (e) { /* ignore */ }
      }
      if (tasks && tasks.length) step.tasks = tasks;
    },

    parseTasksFromResultJson(resultJson) {
      if (!resultJson) return [];
      try {
        const obj = typeof resultJson === "string" ? JSON.parse(resultJson) : resultJson;
        if (Array.isArray(obj.tasks)) return obj.tasks;
        if (Array.isArray(obj)) return obj;
      } catch (e) { /* ignore */ }
      return [];
    },

    formatResultSummaryFromJson(resultJson) {
      if (!resultJson) return "";
      try {
        const obj = typeof resultJson === "string" ? JSON.parse(resultJson) : resultJson;
        return this.formatResultSummary(obj);
      } catch (e) {
        return String(resultJson);
      }
    },

    formatResultSummary(result) {
      if (!result) return "";
      if (typeof result === "string") return result;
      try {
        const copy = { ...result };
        if (copy.tasks) delete copy.tasks;
        const keys = Object.keys(copy);
        if (keys.length === 0) return "";
        return JSON.stringify(copy, null, 2);
      } catch (e) {
        return String(result);
      }
    },

    taskTitle(task) {
      return task.title || task.name || task.domain || task.taskName || "未命名任务";
    },

    taskTables(task) {
      const tables = task.tables || task.tableNames || task.tableList || [];
      return Array.isArray(tables) ? tables : [];
    },

    toggleStep(step) {
      step.collapsed = !step.collapsed;
    },

    stepStatusType(status) {
      return { running: "warning", success: "success", failed: "danger" }[status] || "info";
    },

    stepStatusLabel(status) {
      return { running: "执行中", success: "完成", failed: "失败" }[status] || status;
    },

    handleDeleteOntology() {
      this.$confirm("确认删除该数据源的本体吗？删除后将保留上次分析结果，可直接再次生成。", "提示", {
        type: "warning"
      }).then(async () => {
        this.deleting = true;
        try {
          const res = await deleteOntology({ dsId: this.dsId });
          if (res && res.code === 200) {
            this.$message.success("删除成功");
            this.hasOntology = false;
            this.generateSuccess = false;
            this.steps = [];
            this.stepMap = {};
            this.systemMessages = [];
            await this.refreshDsStatus();
            await this.loadBuildSession();
          }
        } catch (e) {
          this.$message.error("删除失败");
        } finally {
          this.deleting = false;
        }
      }).catch(() => {});
    },

    goPreview() {
      goOntologyPage(this.$router, "/ontologyBuilder/preview", { dsId: this.dsId });
    },

    scrollBottom() {
      this.$nextTick(() => {
        const el = this.$refs.messageArea;
        if (el) el.scrollTop = el.scrollHeight;
      });
    }
  }
};
</script>

<style scoped lang="scss">
.ontology-generate {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px);
  background: #f5f7fa;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.toolbar-label {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
}

.message-area {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}

.empty-hint {
  text-align: center;
  color: #c0c4cc;
  padding-top: 80px;
  i { font-size: 48px; display: block; margin-bottom: 12px; }
  p { font-size: 14px; }
}

.sys-message {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 14px;
  margin-bottom: 12px;
  background: #ecf5ff;
  border-radius: 8px;
  font-size: 13px;
  color: #409eff;
  line-height: 1.5;
  i { margin-top: 2px; }
}

/* 助手气泡 */
.assistant-row {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  align-items: flex-start;
}

.assistant-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #66b1ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 16px;
  margin-top: 4px;
}

.step-avatar {
  background: linear-gradient(135deg, #67c23a, #85ce61);
}

.assistant-bubble {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 12px;
  padding: 14px 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  border: 1px solid #ebeef5;
}

.bubble-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
  font-weight: 500;
}

/* 思考块 */
.thinking-block {
  margin-bottom: 12px;
}

.thinking-header {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  user-select: none;
  padding: 6px 0;
  color: #909399;
  font-size: 12px;

  &:hover { color: #606266; }
}

.thinking-arrow {
  font-size: 11px;
}

.thinking-title {
  font-weight: 500;
}

.thinking-loading {
  font-size: 12px;
  margin-left: 4px;
}

.thinking-body {
  border-left: 3px solid #dcdfe6;
  background: #f8f9fb;
  border-radius: 0 6px 6px 0;
  padding: 8px 12px;
  margin-top: 4px;
}

.thinking-text {
  font-size: 12px;
  color: #909399;
  line-height: 1.65;
  white-space: pre-wrap;
  margin: 0;
  font-family: inherit;
}

.cursor-blink {
  animation: blink 1s step-end infinite;
}

@keyframes blink {
  50% { opacity: 0; }
}

.answer-block {
  font-size: 14px;
  color: #303133;
  line-height: 1.75;
}

.typing-hint {
  font-size: 13px;
  color: #909399;
  i { margin-right: 4px; }
}

/* 步骤卡片 */
.step-card {
  &.step-running { border-left: 3px solid #e6a23c; }
  &.step-success { border-left: 3px solid #67c23a; }
  &.step-failed { border-left: 3px solid #f56c6c; }
}

.step-header {
  cursor: pointer;
  user-select: none;
  margin: -4px 0 0;
  padding-bottom: 4px;

  &:hover .step-title { color: #409eff; }
}

.step-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.step-arrow {
  color: #909399;
  font-size: 12px;
}

.step-title {
  flex: 1;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  transition: color 0.15s;
}

.step-body {
  padding-top: 8px;
  border-top: 1px solid #f0f2f5;
  margin-top: 8px;
}

.task-list {
  margin-bottom: 12px;
}

.task-list-title {
  font-size: 11px;
  color: #909399;
  letter-spacing: 0.5px;
  margin-bottom: 6px;
}

.task-item {
  display: flex;
  gap: 10px;
  padding: 10px 12px;
  margin-bottom: 6px;
  background: #f8f9fb;
  border-radius: 8px;
  border-left: 3px solid #409eff;
}

.task-index {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.task-name {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
}

.task-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  line-height: 1.5;
}

.task-tables {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.step-result {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #ebeef5;
}

.result-label {
  font-size: 11px;
  color: #c0c4cc;
  display: block;
  margin-bottom: 4px;
}

.result-text {
  font-size: 11px;
  color: #909399;
  line-height: 1.5;
  white-space: pre-wrap;
  margin: 0;
  font-family: "SF Mono", Monaco, Consolas, monospace;
  max-height: 120px;
  overflow-y: auto;
  background: transparent;
  padding: 0;
}

.footer-bar {
  flex-shrink: 0;
  padding: 14px 20px;
  background: #fff;
  border-top: 1px solid #ebeef5;
  display: flex;
  align-items: flex-end;
  gap: 16px;
}

.footer-main {
  flex: 1;
  min-width: 0;
}

.footer-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  padding-bottom: 2px;
}

.supplement-input {
  width: 100%;
}

.file-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
}

.file-hint {
  font-size: 11px;
  color: #c0c4cc;
}

.file-upload {
  display: inline-block;
}
</style>
