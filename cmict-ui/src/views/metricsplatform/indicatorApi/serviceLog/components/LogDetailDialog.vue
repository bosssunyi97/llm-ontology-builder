<!-- 日志详情弹窗（Vue2 版） -->
<template>
  <el-dialog
    title="日志详情"
    :visible.sync="dialogVisible"
    width="800px"
    :close-on-click-modal="false"
    append-to-body
  >
    <div class="log-detail">
      <div class="detail-row">
        <div class="detail-item">
          <span class="detail-label">服务名称：</span>
          <span class="detail-value">{{ logData.serviceName }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">服务ID：</span>
          <span class="detail-value">{{ logData.serviceId }}</span>
        </div>
      </div>
      <div class="detail-row">
        <div class="detail-item">
          <span class="detail-label">服务调用开始时间：</span>
          <span class="detail-value">{{ logData.startTime }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">服务调用IP地址：</span>
          <span class="detail-value">{{ logData.ipAddress }}</span>
        </div>
      </div>
      <div class="detail-content">
        <div class="content-label">日志内容：</div>
        <div class="content-area">
          <pre>{{ logData.logMessage }}</pre>
        </div>
      </div>
    </div>
    <div slot="footer">
      <el-button @click="dialogVisible = false">关闭</el-button>
    </div>
  </el-dialog>
</template>

<script>
export default {
  name: "LogDetailDialog",
  props: {
    visible: { type: Boolean, default: false },
    logData: { type: Object, default: () => ({}) }
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    }
  }
};
</script>

<style scoped>
.log-detail { padding: 20px; }
.detail-row { display: flex; margin-bottom: 20px; }
.detail-item { flex: 1; display: flex; align-items: flex-start; }
.detail-label { color: #606266; margin-right: 8px; min-width: 130px; text-align: right; }
.detail-value { color: #333; flex: 1; word-break: break-all; }
.detail-content { margin-top: 20px; }
.content-label { color: #606266; margin-bottom: 8px; }
.content-area {
  background-color: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 16px;
  min-height: 200px;
  max-height: 400px;
  overflow: auto;
}
.content-area pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  font-family: Consolas, Monaco, monospace;
  font-size: 14px;
  line-height: 1.5;
  color: #333;
}
</style>
