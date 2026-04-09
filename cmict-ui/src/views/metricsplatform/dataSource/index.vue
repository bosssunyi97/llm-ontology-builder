<template>
  <div class="app-container data-source">
    <el-card class="box-card">
      <div class="search-area">
        <div class="search-form">
          <div class="form-item">
            <span class="label">数据源标题：</span>
            <el-input
              v-model="searchForm.dsName"
              placeholder="请输入数据源标题"
              class="input-item"
              clearable
            />
          </div>
          <div class="form-item">
            <span class="label">数据源类型：</span>
            <el-select
              v-model="searchForm.dbType"
              placeholder="请选择数据源类型"
              class="input-item"
              style="width: 180px"
              clearable
            >
              <el-option
                v-for="item in databaseList"
                :key="item.dictValue"
                :label="item.dictLabel"
                :value="item.dictValue"
              />
            </el-select>
          </div>
          <div class="form-item">
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card class="box-card" style="margin-top: 15px">
      <el-row :gutter="20" style="margin-bottom: 15px">
        <el-button type="primary" @click="add">新建</el-button>
        <el-button
          type="danger"
          :disabled="multipleSelect.length === 0"
          @click="delateMulti"
        >
          删除
        </el-button>
      </el-row>

      <el-row :gutter="20">
        <el-table
          ref="multipleTableRef"
          v-loading="loading"
          :data="tableData"
          :row-key="getRowKey"
          style="width: 100%"
          height="500"
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            width="55"
            :reserve-selection="true"
          />
          <el-table-column
            prop="dsName"
            label="数据源标题"
            show-overflow-tooltip
          />
          <el-table-column
            prop="dbType"
            label="数据库类型"
            show-overflow-tooltip
          />
          <el-table-column
            prop="jdbcUrl"
            label="地址"
            show-overflow-tooltip
          />
          <el-table-column
            prop="createTime"
            label="创建时间"
            show-overflow-tooltip
          />
          <el-table-column fixed="right" label="操作" width="320">
            <template slot-scope="scope">
              <el-button
                type="text"
                size="mini"
                @click.prevent="detail(scope.row)"
              >
                详情
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click.prevent="edit(scope.row)"
              >
                编辑
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleTest(scope.row)"
              >
                连通测试
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleExtractMetadata(scope.row)"
              >
                元数据AI抽取
              </el-button>
              <el-button
                type="text"
                size="mini"
                style="color: #f56c6c"
                @click.prevent="deleteItem(scope.row.id)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-row>

      <el-row class="mt-4 flex-row-reverse">
        <el-pagination
          :current-page="currentPage"
          :page-size="10"
          background
          layout="total, prev, pager, next, jumper"
          :total="total"
          @current-change="handleCurrentChange"
        />
      </el-row>
    </el-card>

    <AddEdit
      ref="addEditRef"
      :visible.sync="dialogVisible"
      :databaseList="databaseList"
      :initialData="editData"
      :isEdit="isEdit"
      :isDetail="isDetail"
      @success="handleSuccess"
    />

    <el-drawer
      :visible.sync="aiDrawerVisible"
      :with-header="false"
      direction="rtl"
      size="33%"
      append-to-body
    >
      <div class="ai-drawer-wrap">
        <div class="ai-drawer-title">元数据 AI 抽取（{{ aiCurrentDsName || '-' }}）</div>
        <div class="ai-status-row">
          <span class="ai-status-dot" :class="{ running: aiLoading }" />
          <span class="ai-status-text">{{ aiLoading ? '实时分析中' : (aiSummary ? '分析完成' : '已停止') }}</span>
        </div>
        <el-progress
          :percentage="aiProgressPercent"
          :status="aiLoading ? undefined : (aiProgressPercent >= 100 ? 'success' : undefined)"
          :stroke-width="10"
          style="margin: 10px 0 12px"
        />

        <el-alert
          v-if="aiSummary"
          :title="`共 ${aiSummary.totalTables || 0} 张表，成功 ${aiSummary.successTables || 0}，失败 ${aiSummary.failedTables || 0}`"
          type="success"
          :closable="false"
          style="margin-bottom: 12px"
        />

        <div class="ai-log-block">
          <div class="ai-section-title">过程日志</div>
          <div ref="aiLogList" class="ai-log-stream">
            <transition-group name="ai-log-fade" tag="div">
              <div
                v-for="(item, idx) in aiLogs"
                :key="`log_${idx}_${item.message || ''}`"
                class="ai-log-item"
                :class="`is-${item.type || 'info'}`"
              >
                <i :class="item.type === 'error' ? 'el-icon-circle-close' : (item.type === 'success' ? 'el-icon-success' : 'el-icon-info')" />
                <span>{{ item.message }}</span>
              </div>
            </transition-group>
          </div>
          <div v-if="aiLoading" class="ai-loading">处理中，请稍候<span class="ai-loading-dots"><i>.</i><i>.</i><i>.</i></span></div>
        </div>

        <div class="ai-log-block" style="margin-top: 16px;">
          <div class="ai-section-title">表级分析结果</div>
          <el-collapse v-model="aiActivePanels">
            <el-collapse-item
              v-for="(item, idx) in aiTableResults"
              :key="item.tableName + '_' + idx"
              :name="String(idx)"
            >
              <template slot="title">
                <span>{{ item.tableRemark || item.tableName }}</span>
                <el-tag v-if="item.success === true" type="success" size="mini" style="margin-left: 8px;">成功</el-tag>
                <el-tag v-else-if="item.success === false" type="danger" size="mini" style="margin-left: 8px;">失败</el-tag>
                <el-tag v-else type="info" size="mini" style="margin-left: 8px;">分析中</el-tag>
              </template>

              <div v-if="item.thinking">
                <el-collapse v-model="aiThinkingPanels[idx]">
                  <el-collapse-item name="thinking">
                    <template slot="title">大模型思考（可折叠）</template>
                    <pre class="ai-pre">{{ item.thinking }}</pre>
                  </el-collapse-item>
                </el-collapse>
              </div>

              <div v-if="item.result">
                <div class="ai-sub-title">LLM结果</div>
                <pre class="ai-pre">{{ item.result }}</pre>
              </div>

              <div v-if="item.errorMessage" class="ai-error-msg">{{ item.errorMessage }}</div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import AddEdit from "./components/AddEdit.vue";
import {
  getDataSourceApi,
  dictDataList,
  getDataSourceDetailApi,
  deleteDataSourceApi,
  connectivityTest
} from "./api";
import { getToken } from "@/utils/auth";

export default {
  name: "DataSource",
  components: { AddEdit },
  data() {
    return {
      databaseList: [],
      searchForm: {
        dsName: "",
        dbType: ""
      },
      tableData: [],
      loading: false,
      currentPage: 1,
      total: 0,
      multipleSelect: [],
      dialogVisible: false,
      editData: null,
      isEdit: false,
      isDetail: false,

      aiDrawerVisible: false,
      aiLoading: false,
      aiCurrentDsName: "",
      aiLogs: [],
      aiSummary: null,
      aiTableResults: [],
      aiActivePanels: [],
      aiThinkingPanels: {},
      aiTableIndexMap: {},
      aiDoneReceived: false
    };
  },
  created() {
    this.getDatabaseList();

    // 支持从路由 query 预填筛选条件
    const dbTypeFromQuery = this.$route && this.$route.query ? this.$route.query.dbType : "";
    if (dbTypeFromQuery) {
      this.searchForm.dbType = dbTypeFromQuery;
    }

    this.handleSearch();
  },
  computed: {
    aiProgressPercent() {
      const total = this.aiSummary && this.aiSummary.totalTables ? Number(this.aiSummary.totalTables) : 0;
      if (!total) {
        return this.aiLoading ? 5 : 0;
      }
      const done = Number((this.aiSummary.successTables || 0) + (this.aiSummary.failedTables || 0));
      const percent = Math.floor((done / total) * 100);
      if (this.aiLoading && percent < 95) {
        return Math.max(percent, 8);
      }
      return Math.min(percent, 100);
    }
  },
  methods: {
    getRowKey(row) {
      return row.id;
    },
    clearSelection() {
      this.multipleSelect = [];
      if (this.$refs.multipleTableRef) {
        this.$refs.multipleTableRef.clearSelection();
      }
    },
    async getDatabaseList() {
      try {
        const res = await dictDataList();
        if (res && res.code === 200) {
          this.databaseList = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取数据库列表失败", e);
      }
    },

    search() {
      this.currentPage = 1;
      this.clearSelection();
      this.handleSearch();
    },

    async handleSearch() {
      try {
        this.loading = true;
        const res = await getDataSourceApi({
          ...this.searchForm,
          currentPage: this.currentPage,
          pageSize: 10
        });
        if (res && res.code === 200) {
          this.tableData = (res.data && res.data.records) || [];
          this.total = Number((res.data && (res.data.total || res.data.totalCount)) || 0);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("查询失败，请稍后重试", e);
      } finally {
        this.loading = false;
      }
    },

    handleReset() {
      this.searchForm.dsName = "";
      this.searchForm.dbType = "";
      this.currentPage = 1;
      this.clearSelection();
      this.handleSearch();
    },

    handleSelectionChange(val) {
      this.multipleSelect = (val || []).map(item => item.id);
    },

    delateMulti() {
      this.$confirm("确定要删除吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => {
          this.deleteMultiApi();
        })
        .catch(() => {
          this.$message.info("已取消删除");
        });
    },

    async deleteMultiApi() {
      try {
        const res = await deleteDataSourceApi({
          idList: this.multipleSelect.map(String)
        });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.clearSelection();
          this.currentPage = 1;
          this.handleSearch();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("删除失败，请稍后重试", e);
      }
    },

    handleCurrentChange(val) {
      this.currentPage = val;
      this.handleSearch();
    },

    add() {
      this.isEdit = false;
      this.isDetail = false;
      this.editData = null;
      this.dialogVisible = true;
    },

    async edit(row) {
      this.isEdit = true;
      this.isDetail = false;
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200) {
        this.editData = res.data;
        this.dialogVisible = true;
      }
    },

    async detail(row) {
      this.isEdit = false;
      this.isDetail = true;
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200) {
        this.editData = res.data;
        this.dialogVisible = true;
      }
    },

    handleSuccess() {
      this.currentPage = 1;
      this.handleSearch();
    },

    deleteItem(id) {
      this.$confirm("确定要删除吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => {
          this.deleteItemApi(id);
        })
        .catch(() => {
          this.$message.info("已取消删除");
        });
    },

    async deleteItemApi(id) {
      try {
        const res = await deleteDataSourceApi({ idList: [String(id)] });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.currentPage = 1;
          this.handleSearch();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("删除失败，请稍后重试", e);
      }
    },

    // 元数据 AI 抽取（按数据源 id，SSE流式）
    async handleExtractMetadata(row) {
      this.aiDrawerVisible = true;
      this.aiLoading = true;
      this.aiCurrentDsName = row.dsName || "";
      this.aiLogs = [
        { type: "info", message: "已发起抽取任务，正在连接数据源..." }
      ];
      this.aiSummary = null;
      this.aiTableResults = [];
      this.aiActivePanels = [];
      this.aiThinkingPanels = {};
      this.aiTableIndexMap = {};
      this.aiDoneReceived = false;

      const url = `${process.env.VUE_APP_BASE_API}/agent/datasource/metadata/extract/stream`;
      const token = getToken();

      try {
        const resp = await fetch(url, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`
          },
          body: JSON.stringify({
            dsId: String(row.id),
            sampleRows: 5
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

          blocks.forEach(block => {
            this.handleSseBlock(block);
          });

          if (this.aiDoneReceived) {
            await reader.cancel();
            break;
          }
        }

        if (buffer && buffer.trim()) {
          this.handleSseBlock(buffer);
        }

        this.finalizePendingTableResults();
        this.$message.success("元数据AI抽取完成");
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("元数据AI抽取失败", e);
        this.aiLogs.push({
          type: "error",
          message: e && e.message ? e.message : "元数据AI抽取失败"
        });
        this.scrollAiLogBottom();
      } finally {
        this.aiLoading = false;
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

      this.applySseEvent(eventName, payload);
    },

    applySseEvent(eventName, payload) {
      if (eventName === "log") {
        this.aiLogs.push(payload || { type: "info", message: "" });
        this.scrollAiLogBottom();
        return;
      }

      if (eventName === "table_start") {
        this.ensureTableResultItem(payload || {});
        return;
      }

      if (eventName === "table_chunk") {
        const item = payload || {};
        const idx = this.ensureTableResultItem(item);
        const split = this.splitThinkingForStreaming(item.chunk, item.thinking, item.result);
        this.$set(this.aiTableResults[idx], "thinking", split.thinking || "");
        this.$set(this.aiTableResults[idx], "result", split.result || "");
        this.$set(this.aiTableResults[idx], "success", null);
        this.$set(this.aiThinkingPanels, idx, split.thinking ? ["thinking"] : []);
        return;
      }

      if (eventName === "table_result") {
        const item = payload || {};
        const idx = this.ensureTableResultItem(item);
        this.$set(this.aiTableResults, idx, {
          ...this.aiTableResults[idx],
          ...item,
          thinking: item.thinking || "",
          result: item.result || ""
        });
        this.$set(this.aiThinkingPanels, idx, item.thinking ? ["thinking"] : []);
        return;
      }

      if (eventName === "summary") {
        this.aiSummary = {
          totalTables: payload.totalTables || 0,
          successTables: payload.successTables || 0,
          failedTables: payload.failedTables || 0
        };
        return;
      }

      if (eventName === "error") {
        const message = payload && payload.message ? payload.message : "处理失败";
        this.aiLogs.push({ type: "error", message });
        this.scrollAiLogBottom();
        return;
      }

      if (eventName === "done") {
        this.aiDoneReceived = true;
        this.aiLogs.push({ type: "success", message: "已完成。" });
        this.finalizePendingTableResults();
        this.scrollAiLogBottom();
      }
    },

    finalizePendingTableResults() {
      const finalized = (this.aiTableResults || []).map(item => {
        if (item && item.success === null) {
          const hasError = !!item.errorMessage;
          const hasOutput = !!(item.result || item.thinking);
          return {
            ...item,
            success: hasError ? false : hasOutput
          };
        }
        return item;
      });
      this.aiTableResults = finalized;
    },

    ensureTableResultItem(item) {
      const tableName = item && item.tableName ? item.tableName : "";
      let idx = tableName && this.aiTableIndexMap[tableName] !== undefined
        ? this.aiTableIndexMap[tableName]
        : -1;

      if (idx === -1) {
        idx = this.aiTableResults.length;
        this.aiTableResults.push({
          tableName: tableName || `table_${idx}`,
          tableRemark: (item && item.tableRemark) || "",
          thinking: "",
          result: "",
          success: null,
          errorMessage: ""
        });
        if (tableName) {
          this.$set(this.aiTableIndexMap, tableName, idx);
        }
      }

      this.aiActivePanels = this.aiTableResults.map((_, panelIdx) => String(panelIdx));
      return idx;
    },

    splitThinkingForStreaming(chunk, thinking, result) {
      if (typeof thinking === "string" || typeof result === "string") {
        return {
          thinking: typeof thinking === "string" ? thinking : "",
          result: typeof result === "string" ? result : ""
        };
      }

      const text = (chunk || "").trim();
      if (!text) {
        return { thinking: "", result: "" };
      }

      if (text.startsWith("<think>")) {
        const endIdx = text.indexOf("</think>");
        if (endIdx >= 0) {
          return {
            thinking: text.substring("<think>".length, endIdx).trim(),
            result: text.substring(endIdx + "</think>".length).trim()
          };
        }
        return { thinking: text.substring("<think>".length).trim(), result: "" };
      }

      if (text.startsWith("<thinking>")) {
        const endIdx = text.indexOf("</thinking>");
        if (endIdx >= 0) {
          return {
            thinking: text.substring("<thinking>".length, endIdx).trim(),
            result: text.substring(endIdx + "</thinking>".length).trim()
          };
        }
        return { thinking: text.substring("<thinking>".length).trim(), result: "" };
      }

      return { thinking: "", result: text };
    },

    scrollAiLogBottom() {
      this.$nextTick(() => {
        const el = this.$refs.aiLogList;
        if (el) {
          el.scrollTop = el.scrollHeight;
        }
      });
    },

    // 连通测试（按数据源 id）
    async handleTest(row) {
      try {
        const res = await connectivityTest({ id: row.id });
        if (res && res.code === 200) {
          this.$message.success((res.msg || res.message) || "测试连接成功");
        } else if (res && (res.msg || res.message)) {
          this.$message.error(res.msg || res.message);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("连通测试失败", e);
      }
    }
  }
};
</script>

<style scoped lang="scss">
.el-card {
  border: 0;
}
.data-source {
  height: 100%;
}
.el-form-item {
  margin-bottom: 0;
}
.red-tag {
  color: red;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}

.form-item {
  display: flex;
  align-items: center;
  margin-right: 20px;
}

.label {
  white-space: nowrap;
  margin-right: 8px;
}

.ai-drawer-wrap {
  padding: 16px;
  height: 100%;
  overflow-y: auto;
}

.ai-drawer-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

.ai-section-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
}

.ai-sub-title {
  font-size: 13px;
  font-weight: 600;
  margin: 8px 0;
}

.ai-pre {
  white-space: pre-wrap;
  word-break: break-all;
  background: #f5f7fa;
  border-radius: 4px;
  padding: 10px;
  margin: 0;
  line-height: 1.6;
  font-size: 12px;
}

.ai-loading {
  color: #909399;
  font-size: 12px;
}

.ai-error-msg {
  color: #f56c6c;
  margin-top: 8px;
}

.ai-status-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #c0c4cc;
}

.ai-status-dot.running {
  background: #67c23a;
  animation: aiPulse 1.2s infinite;
}

.ai-status-text {
  font-size: 12px;
  color: #606266;
}

.ai-log-stream {
  max-height: 240px;
  overflow-y: auto;
  background: #f8fafc;
  border-radius: 6px;
  padding: 8px;
}

.ai-log-item {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 12px;
  line-height: 1.5;
  padding: 6px 8px;
  border-radius: 4px;
  margin-bottom: 6px;
}

.ai-log-item i {
  margin-top: 2px;
}

.ai-log-item.is-info {
  background: #ecf5ff;
  color: #409eff;
}

.ai-log-item.is-success {
  background: #f0f9eb;
  color: #67c23a;
}

.ai-log-item.is-error {
  background: #fef0f0;
  color: #f56c6c;
}

.ai-loading-dots i {
  display: inline-block;
  font-style: normal;
  animation: aiDots 1.2s infinite;
  margin-left: 1px;
}

.ai-loading-dots i:nth-child(2) {
  animation-delay: 0.2s;
}

.ai-loading-dots i:nth-child(3) {
  animation-delay: 0.4s;
}

.ai-log-fade-enter-active,
.ai-log-fade-leave-active {
  transition: all 0.25s ease;
}

.ai-log-fade-enter,
.ai-log-fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@keyframes aiPulse {
  0% { box-shadow: 0 0 0 0 rgba(103, 194, 58, 0.6); }
  70% { box-shadow: 0 0 0 8px rgba(103, 194, 58, 0); }
  100% { box-shadow: 0 0 0 0 rgba(103, 194, 58, 0); }
}

@keyframes aiDots {
  0%, 80%, 100% { opacity: 0.2; }
  40% { opacity: 1; }
}
</style>
