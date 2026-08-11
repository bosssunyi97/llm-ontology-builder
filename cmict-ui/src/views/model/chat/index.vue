<template>
  <div class="chat-container">
    <!-- 左侧：会话列表 -->
    <div class="chat-sidebar">
      <div class="sidebar-header">
        <span class="sidebar-title">对话列表</span>
        <el-button type="primary" size="mini" icon="el-icon-plus" @click="handleNewChat">新建对话</el-button>
      </div>

      <!-- 模型选择 -->
      <div class="model-select-wrap">
        <el-select
          v-model="selectedModelId"
          placeholder="选择模型（默认LLM）"
          clearable
          size="small"
          style="width:100%"
          @change="handleModelChange"
        >
          <el-option
            v-for="m in modelList"
            :key="m.id"
            :label="m.modelName + (m.isDefault === 1 ? ' [默认]' : '')"
            :value="m.id"
          />
        </el-select>
      </div>

      <div class="session-list" v-loading="sessionLoading">
        <div
          v-for="s in sessionList"
          :key="s.sessionId"
          class="session-item"
          :class="{ active: currentSessionId === s.sessionId }"
          @click="handleSelectSession(s)"
        >
          <div class="session-name">{{ s.sessionName || '新对话' }}</div>
          <div class="session-time">{{ formatTime(s.updateTime) }}</div>
          <el-button
            class="session-delete-btn"
            type="text"
            icon="el-icon-delete"
            @click.stop="handleDeleteSession(s)"
          />
        </div>
        <div v-if="sessionList.length === 0" class="empty-tip">暂无对话记录</div>
      </div>
    </div>

    <!-- 右侧：对话区 -->
    <div class="chat-main">
      <!-- 消息列表 -->
      <div class="message-list" ref="messageList">
        <div v-if="!currentSessionId && messageList.length === 0" class="welcome-tip">
          <i class="el-icon-chat-line-round" style="font-size:48px;color:#ddd;display:block;text-align:center;margin-bottom:12px;"></i>
          <p>选择一个会话或新建对话开始聊天</p>
          <p style="font-size:12px;color:#aaa;">支持多轮记忆对话</p>
        </div>

        <template v-for="(msg, idx) in messageList">
          <!-- 用户消息 -->
          <div v-if="msg.role === 'user'" :key="idx" class="message-row user">
            <div class="message-bubble user-bubble">
              <div class="bubble-content">{{ msg.content }}</div>
            </div>
            <div class="avatar user-avatar">我</div>
          </div>
          <!-- 助手消息 -->
          <div v-else-if="msg.role === 'assistant'" :key="idx" class="message-row assistant">
            <div class="avatar assistant-avatar">AI</div>
            <div class="message-bubble assistant-bubble">
              <div class="bubble-content" v-html="renderMarkdown(msg.content)"></div>
            </div>
          </div>
        </template>

        <!-- 打字中效果 -->
        <div v-if="replying" class="message-row assistant">
          <div class="avatar assistant-avatar">AI</div>
          <div class="message-bubble assistant-bubble">
            <div class="bubble-content typing">
              <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="3"
          placeholder="输入消息，Ctrl+Enter 发送"
          resize="none"
          :disabled="replying"
          @keydown.ctrl.enter.native="handleSend"
        />
        <div class="input-actions">
          <el-button
            type="primary"
            :loading="replying"
            :disabled="!inputText.trim()"
            @click="handleSend"
          >发送 (Ctrl+Enter)</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { chatSend, chatSessions, chatMessages, chatDeleteSession } from "./api";
import { modelConfigList } from "../config/api";

export default {
  name: "ModelChat",
  data() {
    return {
      // 模型选择
      modelList: [],
      selectedModelId: null,

      // 会话
      sessionLoading: false,
      sessionList: [],
      currentSessionId: null,

      // 消息
      messageList: [],
      replying: false,
      inputText: ""
    };
  },
  created() {
    this.loadModels();
    this.loadSessions();
  },
  methods: {
    // ---- 加载模型列表 ----
    async loadModels() {
      try {
        const res = await modelConfigList({ modelType: "LLM" });
        if (res && res.code === 200) {
          this.modelList = res.data || [];
          // 自动选中默认模型
          const def = this.modelList.find(m => m.isDefault === 1);
          if (def) this.selectedModelId = def.id;
        }
      } catch (e) {
        console.error("加载模型列表失败", e);
      }
    },

    // ---- 加载会话列表 ----
    async loadSessions() {
      try {
        this.sessionLoading = true;
        const res = await chatSessions();
        if (res && res.code === 200) {
          this.sessionList = res.data || [];
        }
      } catch (e) {
        console.error("加载会话列表失败", e);
      } finally {
        this.sessionLoading = false;
      }
    },

    // ---- 新建对话 ----
    handleNewChat() {
      if (this.modelList.length === 0) {
        this.$message.warning("请先在「模型配置」中添加并启用一个LLM模型");
        return;
      }
      this.currentSessionId = null;
      this.messageList = [];
    },

    handleModelChange() {
      // 切换模型时如果是新对话，直接用新模型；如果是已有会话，提示用户
      if (this.currentSessionId) {
        this.$message.info("切换模型将对当前会话新消息生效（原历史不受影响）");
      }
    },

    // ---- 选择会话 ----
    async handleSelectSession(session) {
      if (this.currentSessionId === session.sessionId) return;
      this.currentSessionId = session.sessionId;
      await this.loadMessages(session.sessionId);
    },

    async loadMessages(sessionId) {
      try {
        const res = await chatMessages({ sessionId });
        if (res && res.code === 200) {
          this.messageList = res.data || [];
          this.$nextTick(() => this.scrollToBottom());
        }
      } catch (e) {
        console.error("加载消息失败", e);
      }
    },

    // ---- 发送消息 ----
    async handleSend() {
      const text = this.inputText.trim();
      if (!text || this.replying) return;

      if (this.modelList.length === 0) {
        this.$message.warning("请先在「模型配置」中添加并启用一个LLM模型");
        return;
      }

      // 乐观渲染用户消息
      this.messageList.push({ role: "user", content: text });
      this.inputText = "";
      this.replying = true;
      this.$nextTick(() => this.scrollToBottom());

      try {
        const dto = {
          sessionId: this.currentSessionId || undefined,
          message: text,
          modelId: this.selectedModelId || undefined
        };
        const res = await chatSend(dto);
        if (res && res.code === 200) {
          const data = res.data || {};
          // 首次创建会话，更新 sessionId
          if (!this.currentSessionId && data.sessionId) {
            this.currentSessionId = data.sessionId;
            await this.loadSessions();
          }
          this.messageList.push({ role: "assistant", content: data.reply || "" });
        } else {
          this.$message.error(res.msg || "发送失败");
          this.messageList.pop(); // 回滚用户消息
          this.inputText = text;
        }
      } catch (e) {
        this.$message.error("发送失败：" + (e.message || "网络错误"));
        this.messageList.pop();
        this.inputText = text;
      } finally {
        this.replying = false;
        this.$nextTick(() => this.scrollToBottom());
      }
    },

    // ---- 删除会话 ----
    handleDeleteSession(session) {
      this.$confirm(`确认删除会话「${session.sessionName || "新对话"}」吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await chatDeleteSession({ sessionId: session.sessionId });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          if (this.currentSessionId === session.sessionId) {
            this.currentSessionId = null;
            this.messageList = [];
          }
          await this.loadSessions();
        }
      }).catch(() => {});
    },

    // ---- 工具方法 ----
    scrollToBottom() {
      const el = this.$refs.messageList;
      if (el) el.scrollTop = el.scrollHeight;
    },

    formatTime(t) {
      if (!t) return "";
      return t.substring(0, 16);
    },

    // 简单 Markdown 渲染（换行 + 代码块）
    renderMarkdown(text) {
      if (!text) return "";
      return text
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/```([\s\S]*?)```/g, "<pre><code>$1</code></pre>")
        .replace(/`([^`]+)`/g, "<code>$1</code>")
        .replace(/\n/g, "<br/>");
    }
  }
};
</script>

<style scoped>
.chat-container {
  display: flex;
  height: calc(100vh - 100px);
  background: #f5f7fa;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
}

/* 左侧侧边栏 */
.chat-sidebar {
  width: 240px;
  min-width: 240px;
  background: #fff;
  border-right: 1px solid #e8ecef;
  display: flex;
  flex-direction: column;
}
.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 12px 10px;
  border-bottom: 1px solid #f0f0f0;
}
.sidebar-title {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
}
.model-select-wrap {
  padding: 10px 12px;
  border-bottom: 1px solid #f0f0f0;
}
.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}
.session-item {
  position: relative;
  padding: 10px 36px 10px 12px;
  cursor: pointer;
  border-radius: 6px;
  margin: 2px 6px;
  transition: background 0.2s;
}
.session-item:hover {
  background: #f5f7fa;
}
.session-item.active {
  background: #ecf5ff;
}
.session-name {
  font-size: 13px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.session-time {
  font-size: 11px;
  color: #aaa;
  margin-top: 2px;
}
.session-delete-btn {
  position: absolute;
  right: 6px;
  top: 50%;
  transform: translateY(-50%);
  padding: 2px;
  color: #ccc;
  opacity: 0;
  transition: opacity 0.2s;
}
.session-item:hover .session-delete-btn {
  opacity: 1;
}
.empty-tip {
  text-align: center;
  color: #bbb;
  font-size: 13px;
  padding: 30px 0;
}

/* 右侧对话区 */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  background: #f5f7fa;
}
.welcome-tip {
  text-align: center;
  color: #aaa;
  margin-top: 80px;
  font-size: 14px;
}
.message-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 18px;
}
.message-row.user {
  flex-direction: row-reverse;
}
.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}
.user-avatar {
  background: #409eff;
  color: #fff;
  margin-left: 10px;
}
.assistant-avatar {
  background: #67c23a;
  color: #fff;
  margin-right: 10px;
}
.message-bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 10px;
  line-height: 1.6;
  font-size: 14px;
  word-break: break-word;
}
.user-bubble {
  background: #409eff;
  color: #fff;
}
.assistant-bubble {
  background: #fff;
  color: #303133;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
}
.bubble-content pre {
  background: #f8f9fa;
  border-radius: 4px;
  padding: 8px;
  overflow-x: auto;
  font-size: 12px;
  margin: 6px 0;
}
.bubble-content code {
  background: rgba(0,0,0,0.08);
  border-radius: 3px;
  padding: 1px 4px;
  font-size: 12px;
}

/* 打字动画 */
.typing {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 0;
}
.dot {
  width: 8px;
  height: 8px;
  background: #67c23a;
  border-radius: 50%;
  animation: dotBounce 1.2s infinite;
}
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes dotBounce {
  0%, 60%, 100% { transform: translateY(0); }
  30% { transform: translateY(-6px); }
}

/* 输入区 */
.input-area {
  background: #fff;
  border-top: 1px solid #e8ecef;
  padding: 12px 16px;
}
.input-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
