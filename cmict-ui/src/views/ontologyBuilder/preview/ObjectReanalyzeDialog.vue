<template>
  <transition name="reanalyze-fade">
    <div v-if="visible" class="reanalyze-overlay">
      <div class="reanalyze-dialog">
        <header class="reanalyze-head">
          <div>
            <div class="kicker">{{ t.pageTitle }}</div>
            <h2>{{ objectName || objectCode }}</h2>
            <div class="head-meta">
              <code>{{ objectCode }}</code>
              <span v-if="tableName" class="table-chip">{{ tableName }}</span>
              <span class="hint">{{ t.scopeHint }}</span>
            </div>
          </div>
          <div class="head-actions">
            <el-select
              v-model="modelId"
              size="small"
              :placeholder="t.selectModel"
              style="width: 220px"
              :disabled="busy"
            >
              <el-option
                v-for="m in modelList"
                :key="m.id"
                :label="m.modelName + (m.isDefault === 1 ? t.defaultTag : '')"
                :value="m.id"
              />
            </el-select>
            <el-button size="small" :disabled="busy" @click="onClose">{{ t.close }}</el-button>
          </div>
        </header>

        <div class="reanalyze-body">
          <aside class="context-pane">
            <section>
              <label>{{ t.scanTitle }}</label>
              <div class="scan-box">
                <div class="scan-line">{{ t.tableLabel }} <code>{{ tableName || '-' }}</code></div>
                <div class="scan-line">{{ t.fieldLabel }} {{ propertyCount }}</div>
                <p class="scan-desc">{{ t.scanDesc }}</p>
              </div>
            </section>
            <section>
              <label>{{ t.noteTitle }}</label>
              <el-input
                v-model="userNote"
                type="textarea"
                :rows="6"
                :disabled="busy"
                :placeholder="t.notePlaceholder"
              />
            </section>
            <section>
              <label>{{ t.uploadTitle }}</label>
              <el-upload
                class="file-upload"
                :show-file-list="false"
                :disabled="busy || files.length >= 5"
                :http-request="addLocalFile"
                accept=".java,.ts,.js,.json,.yml,.yaml,.md,.txt,.xml,.sql,.properties"
              >
                <el-button
                  size="mini"
                  icon="el-icon-upload2"
                  :disabled="busy || files.length >= 5"
                >{{ t.uploadBtn }}</el-button>
              </el-upload>
              <p class="file-hint">{{ t.uploadHint }}</p>
              <el-tag
                v-for="(f, i) in files"
                :key="f.fileName + i"
                size="mini"
                closable
                :disable-transitions="true"
                @close="files.splice(i, 1)"
              >{{ f.fileName }}</el-tag>
            </section>
            <el-button
              type="danger"
              :loading="generating"
              :disabled="!modelId || analyzing"
              @click="startGenerate"
            >{{ t.generateBtn }}</el-button>
          </aside>

          <main class="stream-pane">
            <div class="stream-card">
              <div class="stream-label">
                {{ t.analyzeTitle }}
                <i v-if="analyzing" class="el-icon-loading" />
              </div>
              <div v-if="analyzeThinking || analyzing" class="thinking-block">
                <div class="thinking-header" @click="analyzeThinkingCollapsed = !analyzeThinkingCollapsed">
                  <i :class="analyzeThinkingCollapsed ? 'el-icon-arrow-right' : 'el-icon-arrow-down'" />
                  <span>{{ analyzing ? t.thinking : t.thought }}</span>
                </div>
                <pre v-show="!analyzeThinkingCollapsed" class="thinking-text">{{ analyzeThinking }}<span v-if="analyzing" class="cursor">|</span></pre>
              </div>
              <div v-if="analyzeContent" class="answer-block">
                <MarkdownRenderer :text="analyzeContent" />
              </div>
              <div v-if="!analyzeContent && !analyzing && !analyzeThinking" class="empty-stream">
                {{ t.analyzeEmpty }}
              </div>
            </div>

            <div v-if="generating || generatePhase" ref="genCard" class="stream-card generate-card">
              <div class="stream-label">
                {{ t.generateTitle }}
                <span v-if="generating || generateElapsed" class="elapsed">
                  <i v-if="generating" class="el-icon-loading" />
                  {{ t.elapsed }} {{ elapsedText }}
                  <em v-if="generating && generatePhase === 'llm'">{{ etaHint }}</em>
                </span>
              </div>
              <ol class="phase-list">
                <li :class="phaseClass('llm')">
                  <i :class="phaseIcon('llm')" />
                  <div>
                    <div class="phase-name">{{ t.phaseLlm }}</div>
                    <div class="phase-sub">{{ etaLine }}</div>
                  </div>
                </li>
                <li :class="phaseClass('merge')">
                  <i :class="phaseIcon('merge')" />
                  <div>
                    <div class="phase-name">{{ t.phaseMerge }}</div>
                    <div class="phase-sub">{{ t.phaseMergeSub }}</div>
                  </div>
                </li>
                <li :class="phaseClass('done')">
                  <i :class="phaseIcon('done')" />
                  <div>
                    <div class="phase-name">{{ t.phaseDone }}</div>
                    <div class="phase-sub">{{ t.phaseDoneSub }}</div>
                  </div>
                </li>
              </ol>
              <div v-if="generatePhase === 'done'" class="wait-tip is-ok">{{ t.doneHint }}</div>
              <div v-else-if="generating" class="wait-tip">{{ waitTip }}</div>
              <div v-if="generateThinking" class="thinking-block">
                <div class="thinking-header" @click="generateThinkingCollapsed = !generateThinkingCollapsed">
                  <i :class="generateThinkingCollapsed ? 'el-icon-arrow-right' : 'el-icon-arrow-down'" />
                  <span>{{ generating && generatePhase === 'llm' && !generateContent ? t.thinking : t.thought }}</span>
                </div>
                <pre v-show="!generateThinkingCollapsed" class="thinking-text">{{ generateThinking }}<span v-if="generating && !generateContent" class="cursor">|</span></pre>
              </div>
              <div v-if="generateContent" class="json-preview">
                <div class="json-meta">{{ t.liveOutput }} / {{ generateContent.length }} {{ t.chars }}</div>
                <pre ref="genOut">{{ generateContent }}<span v-if="generating && generatePhase === 'llm'" class="cursor">|</span></pre>
              </div>
            </div>
          </main>
        </div>
      </div>
    </div>
  </transition>
</template>

<script>
import MarkdownRenderer from "@/components/MarkdownRenderer";
import { modelConfigList } from "@/views/model/config/api";
import {
  reanalyzeObjectAnalyzeStream,
  reanalyzeObjectGenerateStream
} from "../generate/api";

const ALLOWED_EXT = ["java", "ts", "js", "json", "yml", "yaml", "md", "txt", "xml", "sql", "properties"];

const I18N = {
  pageTitle: "\u91cd\u65b0\u5206\u6790\u5bf9\u8c61",
  scopeHint: "\u53ea\u91cd\u5199\u5bf9\u8c61\u5b57\u6bb5\u4e0e\u53e3\u5f84\uff0c\u4e0d\u6539\u4e1a\u52a1\u57df\u548c\u5bf9\u8c61\u95f4\u5173\u7cfb",
  selectModel: "\u9009\u62e9\u6a21\u578b",
  defaultTag: " [\u9ed8\u8ba4]",
  close: "\u5173\u95ed",
  scanTitle: "\u626b\u63cf\u8868\u4fe1\u606f",
  tableLabel: "\u8868\u540d",
  fieldLabel: "\u5b57\u6bb5",
  scanDesc: "AI \u4f1a\u5148\u8bfb\u53d6\u6570\u636e\u6e90\u626b\u63cf\u7ed3\u679c\u4e2d\u7684\u8868\u7ed3\u6784\u3001\u5b57\u6bb5\u7c7b\u578b\u4e0e\u6ce8\u91ca\uff0c\u518d\u7ed3\u5408\u4f60\u7684\u8865\u5145\u91cd\u65b0\u751f\u6210\u3002",
  noteTitle: "\u8865\u5145\u8bf4\u660e / \u4fee\u6b63\u4e0a\u4e00\u7248",
  notePlaceholder: "\u4f8b\u5982\uff1a\u72b6\u6001\u5b57\u6bb5\u7684\u679a\u4e3e\u542b\u4e49\u3001\u4e1a\u52a1\u952e\u4e0d\u662f id\u3001\u67d0\u5217\u5176\u5b9e\u662f\u5ea6\u91cf\u3001\u9700\u8981\u8865\u5145\u540c\u4e49\u8bcd\u2026",
  uploadTitle: "\u4e0a\u4f20\u6750\u6599",
  uploadBtn: "\u4e0a\u4f20\u6587\u4ef6",
  uploadHint: "\u4ee3\u7801 / Markdown / \u6587\u672c\uff0c\u6700\u591a 5 \u4e2a\uff0c\u5355\u4e2a 2MB",
  generateBtn: "\u57fa\u4e8e\u4ee5\u4e0a\u4fe1\u606f\u91cd\u65b0\u751f\u6210",
  analyzeTitle: "\u521d\u6b65\u5206\u6790",
  thinking: "\u601d\u8003\u4e2d\u2026",
  thought: "\u6df1\u5ea6\u601d\u8003",
  analyzeEmpty: "\u9009\u62e9\u6a21\u578b\u540e\u5c06\u81ea\u52a8\u6839\u636e\u626b\u63cf\u7ed3\u679c\u505a\u521d\u6b65\u5206\u6790",
  generateTitle: "\u91cd\u65b0\u751f\u6210",
  loadModelFail: "\u52a0\u8f7d\u6a21\u578b\u5931\u8d25",
  analyzeFail: "\u521d\u6b65\u5206\u6790\u5931\u8d25\uff1a",
  unknownError: "\u672a\u77e5\u9519\u8bef",
  pickModel: "\u8bf7\u5148\u9009\u62e9\u6a21\u578b",
  generateFail: "\u91cd\u65b0\u751f\u6210\u5931\u8d25\uff1a",
  doneMsg: "\u5bf9\u8c61\u672c\u4f53\u5df2\u91cd\u65b0\u751f\u6210\uff0c\u8bf7\u6838\u5bf9\u540e\u4fdd\u5b58",
  doneHint: "\u5df2\u5199\u56de\u5f53\u524d\u5bf9\u8c61\uff0c\u4e1a\u52a1\u57df\u548c\u5173\u7cfb\u672a\u6539\u52a8",
  elapsed: "\u5df2\u7528",
  phaseLlm: "\u6a21\u578b\u6b63\u5728\u91cd\u5199\u5bf9\u8c61\u672c\u4f53",
  etaShort: "\u9884\u8ba1\u7ea6 1 \u5206\u949f",
  etaMid: "\u9884\u8ba1 1\u20133 \u5206\u949f",
  etaLong: "\u9884\u8ba1 2\u20135 \u5206\u949f",
  fieldEtaPrefix: "\u672c\u5bf9\u8c61 ",
  fieldEtaSuffix: " \u4e2a\u5b57\u6bb5\uff0c",
  phaseMerge: "\u5408\u5e76\u626b\u63cf\u5b57\u6bb5\u5e76\u5199\u56de",
  phaseMergeSub: "\u4e0d\u4f1a\u6539\u57df\u548c\u5173\u7cfb\uff0c\u901a\u5e38\u51e0\u79d2\u949f",
  phaseDone: "\u5b8c\u6210",
  phaseDoneSub: "\u53ef\u56de\u8be6\u60c5\u9875\u6838\u5bf9",
  liveOutput: "\u6a21\u578b\u5b9e\u65f6\u8f93\u51fa",
  chars: "\u5b57",
  waitStart: "\u6a21\u578b\u6b63\u5728\u7ec4\u7ec7\u53e3\u5f84\uff0c\u8bf7\u4fdd\u6301\u9875\u9762\u6253\u5f00",
  waitOutput: "\u5df2\u7ecf\u5f00\u59cb\u8f93\u51fa\u7ed3\u679c\uff0c\u8fd8\u5728\u8865\u9f50\u5b57\u6bb5",
  waitLong: "\u4ecd\u5728\u751f\u6210\u4e2d\uff0c\u590d\u6742\u5bf9\u8c61\u53ef\u80fd\u8fd8\u8981\u4e00\u4e24\u5206\u949f",
  waitLonger: "\u8017\u65f6\u504f\u957f\uff0c\u8bf7\u52ff\u5173\u95ed\uff1b\u5b57\u6bb5\u8f83\u591a\u65f6\u5c5e\u6b63\u5e38",
  waitMerge: "\u6a21\u578b\u5df2\u8f93\u51fa\u5b8c\u6210\uff0c\u6b63\u5728\u5408\u5e76\u5e76\u5199\u56de",
  analyzeError: "\u5206\u6790\u5931\u8d25",
  generateError: "\u751f\u6210\u5931\u8d25",
  badFileType: "\u6682\u4e0d\u652f\u6301\u8be5\u6587\u4ef6\u7c7b\u578b",
  fileTooLarge: "\u5355\u4e2a\u6587\u4ef6\u4e0d\u80fd\u8d85\u8fc7 2MB",
  fileLimit: "\u6700\u591a\u4e0a\u4f20 5 \u4e2a\u6587\u4ef6",
  readFileFail: "\u8bfb\u53d6\u6587\u4ef6\u5931\u8d25",
  busyClose: "\u6b63\u5728\u5206\u6790\u6216\u751f\u6210\uff0c\u8bf7\u7a0d\u5019"
};

export default {
  name: "ObjectReanalyzeDialog",
  components: { MarkdownRenderer },
  props: {
    visible: { type: Boolean, default: false },
    dsId: { type: [String, Number], default: null },
    objectCode: { type: String, default: "" },
    objectName: { type: String, default: "" },
    tableName: { type: String, default: "" },
    propertyCount: { type: Number, default: 0 }
  },
  data() {
    return {
      t: I18N,
      modelList: [],
      modelId: null,
      userNote: "",
      files: [],
      analyzing: false,
      generating: false,
      analyzeThinking: "",
      analyzeContent: "",
      analyzeThinkingCollapsed: true,
      generateThinking: "",
      generateContent: "",
      generateThinkingCollapsed: false,
      generatePhase: "",
      generateElapsed: 0,
      timer: null
    };
  },
  computed: {
    busy() {
      return this.analyzing || this.generating;
    },
    elapsedText() {
      const s = this.generateElapsed || 0;
      const m = Math.floor(s / 60);
      const sec = String(s % 60).padStart(2, "0");
      return m + ":" + sec;
    },
    waitTip() {
      if (this.generatePhase === "merge") return this.t.waitMerge;
      if (this.generateContent) return this.t.waitOutput;
      if (this.generateElapsed < 25) return this.t.waitStart;
      if (this.generateElapsed < 90) return this.t.waitLong;
      return this.t.waitLonger;
    },
    etaHint() {
      const n = this.propertyCount || 0;
      if (n >= 40) return this.t.etaLong;
      if (n >= 16) return this.t.etaMid;
      return this.t.etaShort;
    },
    etaLine() {
      return this.t.fieldEtaPrefix + (this.propertyCount || 0) + this.t.fieldEtaSuffix + this.etaHint;
    }
  },
  beforeDestroy() {
    this.stopTimer();
  },
  watch: {
    visible(val) {
      if (val) {
        this.resetStream();
        this.userNote = "";
        this.files = [];
        this.ensureModels().then(() => {
          if (this.visible && this.modelId) this.startAnalyze();
        });
      }
    }
  },
  methods: {
    resetStream() {
      this.analyzeThinking = "";
      this.analyzeContent = "";
      this.analyzeThinkingCollapsed = true;
      this.generateThinking = "";
      this.generateContent = "";
      this.generateThinkingCollapsed = false;
      this.generatePhase = "";
      this.generateElapsed = 0;
      this.stopTimer();
    },
    startTimer() {
      this.stopTimer();
      const started = Date.now();
      this.generateElapsed = 0;
      this.timer = setInterval(() => {
        this.generateElapsed = Math.floor((Date.now() - started) / 1000);
      }, 250);
    },
    stopTimer() {
      if (this.timer) {
        clearInterval(this.timer);
        this.timer = null;
      }
    },
    phaseRank(phase) {
      return { llm: 1, merge: 2, done: 3 }[phase] || 0;
    },
    phaseClass(phase) {
      const cur = this.phaseRank(this.generatePhase);
      const mine = this.phaseRank(phase);
      if (mine < cur) return "is-done";
      if (mine === cur) return this.generating ? "is-run" : (phase === "done" ? "is-done" : "is-run");
      return "is-wait";
    },
    phaseIcon(phase) {
      const cls = this.phaseClass(phase);
      if (cls === "is-done") return "el-icon-success";
      if (cls === "is-run") return "el-icon-loading";
      return "el-icon-time";
    },
    scrollGenOut() {
      this.$nextTick(() => {
        const card = this.$refs.genCard;
        if (card && card.scrollIntoView && !this.generateContent && !this.generateThinking) {
          card.scrollIntoView({ behavior: "smooth", block: "start" });
        }
        const el = this.$refs.genOut;
        if (el) el.scrollTop = el.scrollHeight;
      });
    },
    async ensureModels() {
      if (this.modelList.length) return;
      try {
        const res = await modelConfigList({ modelType: "LLM" });
        if (res && res.code === 200) {
          this.modelList = res.data || [];
          const def = this.modelList.find(m => m.isDefault === 1);
          if (def && !this.modelId) this.modelId = def.id;
          else if (!this.modelId && this.modelList[0]) this.modelId = this.modelList[0].id;
        }
      } catch (e) {
        this.$message.error(this.t.loadModelFail);
      }
    },
    buildPayload() {
      return {
        dsId: this.dsId,
        objectCode: this.objectCode,
        modelId: this.modelId,
        userNote: (this.userNote || "").trim() || undefined,
        files: this.files.map(f => ({ fileName: f.fileName, content: f.content }))
      };
    },
    buildGeneratePayload() {
      const payload = this.buildPayload();
      const analysis = (this.analyzeContent || "").trim();
      if (!analysis) {
        return payload;
      }
      const clipped = analysis.length > 8000 ? analysis.slice(0, 8000) + "\n...(truncated)" : analysis;
      const prefix = "【初步分析结论，请把其中的枚举码值写入对应字段的 valueMapping】\n";
      payload.userNote = payload.userNote
        ? payload.userNote + "\n\n" + prefix + clipped
        : prefix + clipped;
      return payload;
    },
    unwrap(payload) {
      let p = payload;
      if (typeof payload === "string") {
        try { p = JSON.parse(payload); } catch (e) { p = { message: payload }; }
      }
      return p && typeof p === "object" ? p : { message: String(payload) };
    },
    async startAnalyze() {
      if (!this.dsId || !this.objectCode || !this.modelId || this.busy) return;
      this.analyzing = true;
      this.analyzeThinking = "";
      this.analyzeContent = "";
      try {
        await reanalyzeObjectAnalyzeStream(
          this.buildPayload(),
          (event, payload) => this.handleAnalyze(event, payload),
          err => { throw err; }
        );
      } catch (e) {
        this.$message.error(this.t.analyzeFail + (e.message || this.t.unknownError));
      } finally {
        this.analyzing = false;
      }
    },
    handleAnalyze(event, payload) {
      const p = this.unwrap(payload);
      const type = p.type || event;
      if (type === "thinking" && p.delta) {
        this.analyzeThinking += p.delta;
        this.analyzeThinkingCollapsed = false;
      } else if (type === "content" && p.delta) {
        this.analyzeContent += p.delta;
      } else if (type === "done") {
        if (p.thinking && !this.analyzeThinking) this.analyzeThinking = p.thinking;
        if (p.content && !this.analyzeContent) this.analyzeContent = p.content;
      } else if (type === "error") {
        throw new Error(p.message || this.t.analyzeError);
      }
    },
    async startGenerate() {
      if (!this.modelId) {
        this.$message.warning(this.t.pickModel);
        return;
      }
      this.generating = true;
      this.generateThinking = "";
      this.generateContent = "";
      this.generateThinkingCollapsed = false;
      this.generatePhase = "llm";
      this.startTimer();
      this.scrollGenOut();
      try {
        await reanalyzeObjectGenerateStream(
          this.buildGeneratePayload(),
          (event, payload) => this.handleGenerate(event, payload),
          err => { throw err; }
        );
      } catch (e) {
        this.$message.error(this.t.generateFail + (e.message || this.t.unknownError));
      } finally {
        this.generating = false;
        this.stopTimer();
      }
    },
    handleGenerate(event, payload) {
      const p = this.unwrap(payload);
      const type = p.type || event;
      if (type === "phase" && p.phase) {
        this.generatePhase = p.phase;
        this.scrollGenOut();
      } else if (type === "thinking" && p.delta) {
        this.generateThinking += p.delta;
        this.generatePhase = this.generatePhase || "llm";
        this.scrollGenOut();
      } else if (type === "content" && p.delta) {
        this.generateContent += p.delta;
        this.generatePhase = "llm";
        this.scrollGenOut();
      } else if (type === "done") {
        this.generatePhase = "done";
        this.stopTimer();
        this.$message.success(this.t.doneMsg);
        const objectJson = p.objectJson;
        setTimeout(() => {
          this.$emit("applied", objectJson);
          this.$emit("close");
        }, 1400);
      } else if (type === "error") {
        throw new Error(p.message || this.t.generateError);
      }
    },
    addLocalFile(req) {
      const file = req.file;
      if (!file) return;
      const ext = (file.name.split(".").pop() || "").toLowerCase();
      if (!ALLOWED_EXT.includes(ext)) {
        this.$message.warning(this.t.badFileType);
        return;
      }
      if (file.size > 2 * 1024 * 1024) {
        this.$message.warning(this.t.fileTooLarge);
        return;
      }
      if (this.files.length >= 5) {
        this.$message.warning(this.t.fileLimit);
        return;
      }
      const reader = new FileReader();
      reader.onload = () => {
        this.files.push({
          fileName: file.name,
          content: String(reader.result || "")
        });
      };
      reader.onerror = () => this.$message.error(this.t.readFileFail);
      reader.readAsText(file);
    },
    onClose() {
      if (this.busy) {
        this.$message.warning(this.t.busyClose);
        return;
      }
      this.$emit("close");
    }
  }
};
</script>

<style scoped lang="scss">
.reanalyze-overlay {
  position: fixed;
  inset: 0;
  z-index: 3200;
  background: rgba(17, 24, 39, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(6px);
}

.reanalyze-dialog {
  width: 92vw;
  height: 92vh;
  max-width: 1560px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 28px 90px rgba(15, 23, 42, 0.22);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.reanalyze-head {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 22px 28px 16px;
  border-bottom: 1px solid #f0f0f0;
  h2 {
    margin: 0;
    font-size: 22px;
    font-weight: 600;
    color: #111827;
  }
}

.kicker {
  font-size: 11px;
  letter-spacing: 1.4px;
  color: #9aa3af;
  text-transform: uppercase;
  margin-bottom: 4px;
}

.head-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 8px;
  code {
    font-size: 12px;
    color: #6b7280;
    background: #f3f4f6;
    padding: 2px 8px;
    border-radius: 4px;
  }
}

.table-chip {
  font-size: 12px;
  color: #2563eb;
  font-family: "SF Mono", Monaco, monospace;
}

.hint {
  font-size: 12px;
  color: #9aa3af;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.reanalyze-body {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 340px 1fr;
}

.context-pane {
  min-height: 0;
  overflow: auto;
  padding: 20px 22px;
  border-right: 1px solid #f0f0f0;
  background: #fcfcfd;
  section { margin-bottom: 18px; }
  label {
    display: block;
    font-size: 11px;
    color: #9aa3af;
    letter-spacing: 0.6px;
    margin-bottom: 8px;
  }
}

.scan-box {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  padding: 12px;
}

.scan-line {
  font-size: 13px;
  color: #374151;
  margin-bottom: 6px;
  code { color: #111827; }
}

.scan-desc, .file-hint {
  margin: 8px 0 0;
  font-size: 12px;
  color: #9aa3af;
  line-height: 1.5;
}

.file-upload { display: inline-block; margin-right: 8px; }

.stream-pane {
  min-height: 0;
  overflow: auto;
  padding: 20px 24px 28px;
  background: #fff;
}

.stream-card {
  border: 1px solid #f0f0f0;
  border-radius: 12px;
  padding: 16px 18px;
  margin-bottom: 16px;
}

.stream-label {
  font-size: 13px;
  font-weight: 600;
  color: #111827;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.thinking-header {
  font-size: 12px;
  color: #6b7280;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.thinking-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
  background: #fafafa;
  border-radius: 8px;
  padding: 10px 12px;
}

.answer-block { font-size: 14px; color: #1f2329; }
.empty-stream { font-size: 13px; color: #c4c4c4; padding: 24px 0; }
.generate-card {
  border-color: #e5e7eb;
  background: #fcfcfd;
}
.elapsed {
  margin-left: auto;
  font-size: 12px;
  font-weight: 500;
  color: #6b7280;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  em {
    font-style: normal;
    color: #9aa3af;
    font-weight: 400;
  }
}
.phase-list {
  list-style: none;
  margin: 0 0 12px;
  padding: 0;
  li {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 8px 0;
    border-bottom: 1px solid #f5f5f5;
    font-size: 13px;
    color: #9aa3af;
    i { margin-top: 2px; }
    &.is-run { color: #111827; font-weight: 600; }
    &.is-done { color: #059669; }
  }
}
.phase-name { line-height: 1.4; }
.phase-sub { margin-top: 2px; font-size: 12px; font-weight: 400; color: #9aa3af; }
.wait-tip {
  margin: 0 0 12px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #f8fafc;
  font-size: 12px;
  color: #475569;
  &.is-ok {
    background: #ecfdf5;
    color: #047857;
  }
}
.json-preview {
  margin-top: 10px;
  .json-meta {
    font-size: 12px;
    color: #9aa3af;
    margin-bottom: 6px;
  }
  pre {
    margin: 0;
    max-height: 280px;
    overflow: auto;
    white-space: pre-wrap;
    word-break: break-word;
    font-size: 12px;
    line-height: 1.55;
    color: #334155;
    background: #f8fafc;
    border-radius: 8px;
    padding: 10px 12px;
  }
}
.cursor { animation: blink 1s step-end infinite; }
@keyframes blink { 50% { opacity: 0; } }

.reanalyze-fade-enter-active, .reanalyze-fade-leave-active { transition: opacity 0.18s ease; }
.reanalyze-fade-enter, .reanalyze-fade-leave-to { opacity: 0; }
</style>
