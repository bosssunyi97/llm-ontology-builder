<template>
  <el-dialog
    :title="title || '任务进度'"
    :visible.sync="dialogVisible"
    width="480px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="closable"
    append-to-body
  >
    <div class="task-progress">
      <el-progress
        :percentage="displayPercent"
        :status="progressStatus"
        :stroke-width="16"
      />
      <div class="task-progress__meta">
        <span>{{ current }}/{{ total }}</span>
        <span class="task-progress__msg">{{ message || "-" }}</span>
      </div>
    </div>
    <div slot="footer" v-if="finished">
      <el-button type="primary" @click="handleClose">关闭</el-button>
    </div>
  </el-dialog>
</template>

<script>
/**
 * 通用任务进度弹窗
 * 用法：绑定 visible + percent/current/total/message/status
 * status: PENDING | RUNNING | SUCCESS | FAILED
 */
export default {
  name: "TaskProgress",
  props: {
    visible: { type: Boolean, default: false },
    title: { type: String, default: "任务进度" },
    percent: { type: Number, default: 0 },
    current: { type: Number, default: 0 },
    total: { type: Number, default: 0 },
    message: { type: String, default: "" },
    status: { type: String, default: "RUNNING" },
    /** 结束后是否允许关闭 */
    closableOnFinish: { type: Boolean, default: true }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible;
      },
      set(val) {
        this.$emit("update:visible", val);
      }
    },
    displayPercent() {
      const p = Number(this.percent) || 0;
      return Math.max(0, Math.min(100, Math.round(p)));
    },
    finished() {
      return this.status === "SUCCESS" || this.status === "FAILED";
    },
    closable() {
      return this.finished && this.closableOnFinish;
    },
    progressStatus() {
      if (this.status === "SUCCESS") return "success";
      if (this.status === "FAILED") return "exception";
      return undefined;
    }
  },
  methods: {
    handleClose() {
      this.dialogVisible = false;
      this.$emit("closed");
    }
  }
};
</script>

<style scoped lang="scss">
.task-progress {
  padding: 8px 4px 0;
}
.task-progress__meta {
  margin-top: 14px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: #646a73;
}
.task-progress__msg {
  flex: 1;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
