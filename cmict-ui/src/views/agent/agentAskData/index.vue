<template>
  <div class="app-container ask-data-page">
    <div class="ask-shell">
      <el-card class="ask-toolbar" shadow="never">
        <div class="toolbar-row">
          <div class="left-tools">
            <span class="tool-label">数据源</span>
            <el-select
              v-model="selectedDsId"
              placeholder="请选择数据源"
              clearable
              filterable
              style="width: 320px"
              @change="handleDsChange"
            >
              <el-option
                v-for="item in dsOptions"
                :key="item.id"
                :label="item.dsName"
                :value="item.id"
              />
            </el-select>
            <el-tag v-if="selectedDsName" type="info" size="mini">当前：{{ selectedDsName }}</el-tag>
          </div>
          <div class="right-tools">
            <el-switch v-model="autoScroll" active-text="自动滚动" inactive-text="手动滚动" />
            <el-button size="mini" icon="el-icon-refresh-left" @click="clearMessages">清空对话</el-button>
          </div>
        </div>
      </el-card>

      <el-card class="ask-chat" shadow="never">
        <div ref="chatPanel" class="chat-panel">
          <div v-if="messages.length === 0" class="chat-empty">
            <i class="el-icon-chat-dot-square" />
            <p>请选择数据源后开始提问，例如：最近30天各地区销售额排行</p>
          </div>

          <div
            v-for="(msg, idx) in messages"
            :key="`msg_${idx}`"
            class="msg-row"
            :class="`is-${msg.role}`"
          >
            <div class="msg-bubble">
              <div class="msg-meta">
                <span>{{ roleText(msg.role) }}</span>
                <span>{{ msg.time }}</span>
              </div>

              <div v-if="msg.role !== 'assistant'" class="msg-content">
                <markdown-renderer :text="msg.content || ''" />
              </div>

              <div v-else class="assistant-content">
                <div class="assistant-process-card">
                  <div class="assistant-section-title">执行步骤</div>
                  <div v-if="msg.steps && msg.steps.length" class="step-list">
                    <div v-for="(step, sIdx) in msg.steps" :key="`step_${idx}_${sIdx}`" class="step-item">
                      <span class="step-status" :class="`is-${step.status}`">{{ statusText(step.status) }}</span>
                      <span class="step-node">{{ nodeLabel(step.node) }}</span>
                      <span class="step-message">{{ step.message || '-' }}</span>
                    </div>
                  </div>
                  <div v-else class="step-empty">等待执行步骤...</div>
                </div>

                <div v-if="msg.outputs && msg.outputs.length" class="assistant-output-list">
                  <div
                    v-for="(output, oIdx) in msg.outputs"
                    :key="`output_${idx}_${oIdx}`"
                    class="assistant-output-item"
                  >
                    <div class="assistant-output-title">{{ nodeLabel(output.node) }} 输出</div>
                    <markdown-renderer :text="output.content || ''" />
                  </div>
                </div>

                <div v-if="msg.finalAnswer" class="final-answer-card">
                  <div class="final-answer-title">最终回答</div>
                  <div class="final-answer-content">
                    <markdown-renderer :text="msg.finalAnswer || ''" />
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-if="loading" class="typing-row">
            <span class="typing-dot" />
            <span class="typing-text">正在分析中...</span>
          </div>
        </div>
      </el-card>

      <el-card class="ask-input" shadow="never">
        <el-input
          v-model="question"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="请输入你的问题，Shift + Enter 换行，Enter 发送"
          :disabled="!selectedDsId || loading"
          @keydown.native="handleInputKeydown"
        />
        <div class="input-actions">
          <el-button :disabled="loading" @click="question = ''">清空输入</el-button>
          <el-button
            type="primary"
            :loading="loading"
            :disabled="!canSend"
            @click="sendQuestion"
          >
            发送
          </el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { dataSourceList } from "./api";
import { getToken } from "@/utils/auth";
import MarkdownRenderer from "@/components/MarkdownRenderer/index.vue";

export default {
  name: "AgentAskData",
  components: {
    MarkdownRenderer
  },
  data() {
    return {
      dsOptions: [],
      selectedDsId: "",
      selectedDsName: "",
      question: "",
      loading: false,
      autoScroll: true,
      messages: [],
      currentAssistantIndex: -1,
      streamSteps: [],
      streamNodeContentMap: {},
      streamNodeOrder: [],
      streamFinalAnswer: "",
      streamDoneReceived: false
    };
  },
  computed: {
    canSend() {
      return !!this.selectedDsId && !!(this.question || "").trim() && !this.loading;
    }
  },
  created() {
    this.loadDataSources();
  },
  methods: {
    async loadDataSources() {
      try {
        const res = await dataSourceList();
        if (res && res.code === 200) {
          this.dsOptions = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("加载数据源失败", e);
      }
    },

    handleDsChange(val) {
      const target = (this.dsOptions || []).find(item => item.id === val);
      this.selectedDsName = target ? target.dsName : "";
    },

    clearMessages() {
      this.messages = [];
      this.currentAssistantIndex = -1;
      this.resetRunBuffers();
    },

    handleInputKeydown(e) {
      if (e.key === "Enter" && !e.shiftKey) {
        e.preventDefault();
        this.sendQuestion();
      }
    },

    async sendQuestion() {
      if (!this.selectedDsId) {
        this.$message.warning("请先选择数据源");
        return;
      }
      const query = (this.question || "").trim();
      if (!query || this.loading) {
        return;
      }

      const time = this.formatNow();
      this.messages.push({ role: "user", time, content: query });
      this.messages.push({ role: "assistant", time, content: "", steps: [], outputs: [], finalAnswer: "" });
      this.currentAssistantIndex = this.messages.length - 1;
      this.resetRunBuffers();
      this.streamDoneReceived = false;
      this.question = "";
      this.loading = true;
      this.scrollBottom();

      const url = `${process.env.VUE_APP_BASE_API}/ai/ask/data/stream`;
      const token = getToken();

      try {
        const resp = await fetch(url, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`
          },
          body: JSON.stringify({
            dsId: String(this.selectedDsId),
            query
          })
        });

        if (!resp.ok || !resp.body) {
          throw new Error(`请求失败：${resp.status}`);
        }

        const reader = resp.body.getReader();
        const decoder = new TextDecoder("utf-8");
        let buffer = "";

        while (true) {
          const { done, value } = await reader.read();
          if (done) break;

          buffer += decoder.decode(value, { stream: true });
          const blocks = buffer.split("\n\n");
          buffer = blocks.pop() || "";
          blocks.forEach(block => this.handleSseBlock(block));

          if (this.streamDoneReceived) {
            await reader.cancel();
            break;
          }
        }

        if (buffer && buffer.trim()) {
          this.handleSseBlock(buffer);
        }
      } catch (e) {
        this.$message.error(e && e.message ? e.message : "智能问数请求失败");
        this.appendStep({ node: "error", status: "error", message: e && e.message ? e.message : "请求失败" });
        this.updateAssistantMessage();
      } finally {
        this.loading = false;
      }
    },

    handleSseBlock(block) {
      if (!block) return;
      const lines = block.split("\n");
      let eventName = "message";
      const dataLines = [];

      lines.forEach(line => {
        if (line.startsWith("event:")) {
          eventName = line.replace("event:", "").trim();
        } else if (line.startsWith("data:")) {
          dataLines.push(line.replace(/^data:\s?/, ""));
        }
      });

      const dataText = dataLines.join("\n");
      let payload = dataText;
      if (dataText) {
        try {
          payload = JSON.parse(dataText);
        } catch (e) {
          payload = dataText;
        }
      }

      this.applyEvent(eventName, payload);
    },

    applyEvent(eventName, payload) {
      if (eventName === "step") {
        this.appendStep(payload || {});
        this.updateAssistantMessage();
        return;
      }

      if (eventName === "llm_chunk") {
        const node = payload && payload.node ? payload.node : "unknown";
        const chunk = payload && payload.chunk ? payload.chunk : "";
        if (!this.streamNodeContentMap[node]) {
          this.$set(this.streamNodeContentMap, node, "");
          this.streamNodeOrder.push(node);
        }
        this.streamNodeContentMap[node] += chunk;
        this.updateAssistantMessage();
        return;
      }

      if (eventName === "result") {
        this.streamFinalAnswer = payload && payload.finalAnswer ? payload.finalAnswer : "";
        this.updateAssistantMessage();
        return;
      }

      if (eventName === "error") {
        this.appendStep({ node: "error", status: "error", message: payload && payload.message ? payload.message : "执行失败" });
        this.updateAssistantMessage();
        return;
      }

      if (eventName === "done") {
        this.streamDoneReceived = true;
        this.loading = false;
        this.appendStep({ node: "finish", status: "end", message: "执行完成" });
        this.updateAssistantMessage();
      }
    },

    appendStep(step) {
      this.streamSteps.push({
        node: step.node || "unknown",
        status: step.status || "running",
        message: step.message || "",
        time: this.formatNow()
      });
    },

    updateAssistantMessage() {
      if (this.currentAssistantIndex < 0 || !this.messages[this.currentAssistantIndex]) {
        return;
      }

      const msg = this.messages[this.currentAssistantIndex];
      const steps = this.streamSteps.map(item => ({ ...item }));
      const outputs = this.streamNodeOrder
        .map(node => ({
          node,
          content: this.streamNodeContentMap[node] || ""
        }))
        .filter(item => !!item.content);

      this.$set(msg, "steps", steps);
      this.$set(msg, "outputs", outputs);
      this.$set(msg, "finalAnswer", this.streamFinalAnswer || "");
      this.$set(msg, "content", "");
      this.scrollBottom();
    },

    resetRunBuffers() {
      this.streamSteps = [];
      this.streamNodeContentMap = {};
      this.streamNodeOrder = [];
      this.streamFinalAnswer = "";
    },

    roleText(role) {
      if (role === "user") return "你";
      if (role === "assistant") return "智能问数 Agent";
      return "系统";
    },

    nodeLabel(node) {
      const map = {
        init: "初始化",
        rewrite: "问题改写",
        skill_select: "技能选择",
        sql_plan: "SQL规划",
        sql_generate: "SQL生成",
        sql_review: "SQL审查",
        sql_execute: "SQL执行",
        answer_summary: "结果总结",
        finish: "完成",
        error: "错误"
      };
      return map[node] || node;
    },

    statusText(status) {
      const map = {
        start: "开始",
        end: "完成",
        running: "进行中",
        error: "失败"
      };
      return map[status] || status;
    },

    formatNow() {
      const d = new Date();
      const h = String(d.getHours()).padStart(2, "0");
      const m = String(d.getMinutes()).padStart(2, "0");
      const s = String(d.getSeconds()).padStart(2, "0");
      return `${h}:${m}:${s}`;
    },

    scrollBottom() {
      if (!this.autoScroll) return;
      this.$nextTick(() => {
        const el = this.$refs.chatPanel;
        if (el) {
          el.scrollTop = el.scrollHeight;
        }
      });
    }
  }
};
</script>

<style scoped lang="scss">
.ask-data-page {
  background: #f7f8fa;
  min-height: calc(100vh - 94px);
}

.ask-shell {
  width: 60%;
  min-width: 860px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ask-toolbar,
.ask-chat,
.ask-input {
  border: 0;
  border-radius: 12px;
}

.toolbar-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.left-tools,
.right-tools {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tool-label {
  font-size: 13px;
  color: #606266;
}

.ask-chat {
  flex: 1;
  min-height: 58vh;
}

.chat-panel {
  height: 58vh;
  overflow-y: auto;
  padding: 6px 4px;
}

.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;
  height: 100%;
  gap: 8px;
}

.chat-empty i {
  font-size: 30px;
}

.msg-row {
  display: flex;
  margin: 12px 0;
}

.msg-row.is-user {
  justify-content: flex-end;
}

.msg-row.is-assistant,
.msg-row.is-system {
  justify-content: flex-start;
}

.msg-bubble {
  max-width: 90%;
  border-radius: 10px;
  padding: 12px 14px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.msg-row.is-user .msg-bubble {
  background: #409eff;
  color: #fff;
  max-width: 70%;
}

.msg-row.is-assistant .msg-bubble,
.msg-row.is-system .msg-bubble {
  background: #fff;
  color: #303133;
}

.msg-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  opacity: 0.75;
  margin-bottom: 8px;
}

.msg-content {
  line-height: 1.65;
  font-size: 13px;
  word-break: break-word;
}

.assistant-content {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.assistant-process-card,
.assistant-output-item {
  border: 1px solid #e9eef5;
  border-radius: 10px;
  background: #fafcff;
  padding: 10px 12px;
}

.assistant-section-title,
.assistant-output-title {
  font-size: 13px;
  font-weight: 700;
  color: #334155;
  margin-bottom: 8px;
}

.step-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.step-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  line-height: 1.5;
}

.step-status {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #e2e8f0;
  color: #475569;
  font-size: 12px;
}

.step-status.is-start,
.step-status.is-running {
  background: #dbeafe;
  color: #1d4ed8;
}

.step-status.is-end {
  background: #dcfce7;
  color: #15803d;
}

.step-status.is-error {
  background: #fee2e2;
  color: #b91c1c;
}

.step-node {
  color: #1f2937;
  font-weight: 600;
}

.step-message {
  color: #4b5563;
}

.step-empty {
  color: #9ca3af;
  font-size: 12px;
}

.assistant-output-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.final-answer-card {
  border: 1px solid #cfe5ff;
  background: linear-gradient(180deg, #f7fbff 0%, #eef6ff 100%);
  border-radius: 10px;
  padding: 12px;
}

.final-answer-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2d3d;
  margin-bottom: 8px;
}

.final-answer-content {
  font-size: 15px;
  line-height: 1.85;
  color: #1f2d3d;
}

.msg-row.is-user .msg-content ::v-deep a,
.msg-row.is-user .msg-content ::v-deep p,
.msg-row.is-user .msg-content ::v-deep li,
.msg-row.is-user .msg-content ::v-deep strong,
.msg-row.is-user .msg-content ::v-deep code {
  color: #fff;
}

.msg-row.is-user .msg-content ::v-deep code {
  background: rgba(255, 255, 255, 0.2);
}

.typing-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  color: #909399;
  font-size: 12px;
}

.typing-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #67c23a;
  animation: pulse 1.2s infinite;
}

.ask-input .input-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 10px;
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(103, 194, 58, 0.6);
  }
  70% {
    box-shadow: 0 0 0 8px rgba(103, 194, 58, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(103, 194, 58, 0);
  }
}
</style>
