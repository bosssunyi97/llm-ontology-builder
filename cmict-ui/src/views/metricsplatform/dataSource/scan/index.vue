<template>
  <div class="app-container data-source-scan">
    <el-card class="box-card">
      <div class="scan-header">
        <div class="scan-title">
          <span class="label">数据源：</span>
          <span class="value">{{ dsName || "-" }}</span>
        </div>
        <div class="scan-actions">
          <el-button
            type="danger"
            plain
            :loading="clearing"
            :disabled="scanning"
            @click="handleClear"
          >
            清空结果
          </el-button>
          <el-button
            :loading="scanning"
            :disabled="clearing"
            @click="handleRescan"
          >
            重新开始扫描
          </el-button>
          <el-button
            type="primary"
            :loading="scanning"
            :disabled="clearing"
            @click="handleScan"
          >
            开始扫描
          </el-button>
          <el-button @click="handleBack">返回</el-button>
        </div>
      </div>
    </el-card>

    <el-card class="box-card" style="margin-top: 15px">
      <el-table v-loading="loading" :data="tableData" style="width: 100%" height="500">
        <el-table-column prop="resourceName" label="资源名称" min-width="120" show-overflow-tooltip>
          <template slot-scope="scope">
            {{ scope.row.resourceName || scope.row.tableName || "-" }}
          </template>
        </el-table-column>
        <el-table-column prop="tableComment" label="表描述" min-width="160" show-overflow-tooltip>
          <template slot-scope="scope">
            {{ scope.row.tableComment || "-" }}
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类别" width="100" show-overflow-tooltip />
        <el-table-column prop="columnCount" label="字段数" width="90" align="center" />
        <el-table-column fixed="right" label="操作" width="100">
          <template slot-scope="scope">
            <el-button type="text" size="mini" @click="handleDetail(scope.row)">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-row class="mt-4 flex-row-reverse">
        <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          background
          layout="total, prev, pager, next, jumper"
          :total="total"
          @current-change="handleCurrentChange"
        />
      </el-row>
    </el-card>

    <DetailDialog
      :visible.sync="detailVisible"
      :object-id="currentObjectId"
      @updated="handleDetailUpdated"
    />

    <TaskProgress
      :visible.sync="progressVisible"
      title="扫描进度"
      :percent="progress.percent"
      :current="progress.current"
      :total="progress.total"
      :message="progress.message"
      :status="progress.status"
      @closed="handleProgressClosed"
    />
  </div>
</template>

<script>
import DetailDialog from "./DetailDialog.vue";
import TaskProgress from "@/components/TaskProgress/index.vue";
import {
  scanDataSourceObjectAsyncApi,
  getDataSourceObjectScanProgressApi,
  pageDataSourceObjectApi,
  clearDataSourceObjectApi
} from "../api";

export default {
  name: "DataSourceScan",
  components: { DetailDialog, TaskProgress },
  data() {
    return {
      dsId: "",
      dsName: "",
      tableData: [],
      loading: false,
      scanning: false,
      clearing: false,
      currentPage: 1,
      pageSize: 10,
      total: 0,
      detailVisible: false,
      currentObjectId: null,
      progressVisible: false,
      progress: {
        percent: 0,
        current: 0,
        total: 0,
        message: "",
        status: "RUNNING"
      },
      pollTimer: null,
      currentTaskId: null
    };
  },
  beforeDestroy() {
    this.stopPoll();
  },
  created() {
    this.dsId = (this.$route.query && this.$route.query.dsId) || "";
    this.dsName = (this.$route.query && this.$route.query.dsName) || "";
    if (this.dsId) {
      this.loadPage();
    }
  },
  methods: {
    async loadPage() {
      if (!this.dsId) {
        this.$message.warning("缺少数据源ID");
        return;
      }
      try {
        this.loading = true;
        const res = await pageDataSourceObjectApi({
          dsId: this.dsId,
          currentPage: this.currentPage,
          pageSize: this.pageSize
        });
        if (res && res.code === 200) {
          this.tableData = (res.data && res.data.records) || [];
          this.total = Number((res.data && (res.data.total || res.data.totalCount)) || 0);
        }
      } catch (e) {
        console.error("查询扫描结果失败", e);
      } finally {
        this.loading = false;
      }
    },
    async doClear() {
      const res = await clearDataSourceObjectApi({ dsId: this.dsId });
      if (res && res.code === 200) {
        this.currentPage = 1;
        this.tableData = [];
        this.total = 0;
        return true;
      }
      if (res && (res.msg || res.message)) {
        this.$message.error(res.msg || res.message);
      }
      return false;
    },
    stopPoll() {
      if (this.pollTimer) {
        clearInterval(this.pollTimer);
        this.pollTimer = null;
      }
    },
    resetProgress() {
      this.progress = {
        percent: 0,
        current: 0,
        total: 0,
        message: "准备开始...",
        status: "RUNNING"
      };
    },
    applyProgress(data) {
      this.progress = {
        percent: Number(data.percent) || 0,
        current: Number(data.current) || 0,
        total: Number(data.total) || 0,
        message: data.message || data.errorMessage || "",
        status: data.status || "RUNNING"
      };
    },
    async startAsyncScan() {
      this.scanning = true;
      this.resetProgress();
      this.progressVisible = true;
      try {
        const res = await scanDataSourceObjectAsyncApi({ dsId: this.dsId });
        if (!(res && res.code === 200 && res.data && res.data.taskId)) {
          this.progress.status = "FAILED";
          this.progress.message = (res && (res.msg || res.message)) || "启动扫描失败";
          this.scanning = false;
          return;
        }
        this.currentTaskId = res.data.taskId;
        this.stopPoll();
        this.pollTimer = setInterval(() => {
          this.pollProgress();
        }, 800);
        await this.pollProgress();
      } catch (e) {
        console.error("启动异步扫描失败", e);
        this.progress.status = "FAILED";
        this.progress.message = "启动扫描失败";
        this.scanning = false;
      }
    },
    async pollProgress() {
      if (!this.currentTaskId) return;
      try {
        const res = await getDataSourceObjectScanProgressApi({ taskId: this.currentTaskId });
        if (!(res && res.code === 200 && res.data)) {
          return;
        }
        this.applyProgress(res.data);
        const status = res.data.status;
        if (status === "SUCCESS" || status === "FAILED") {
          this.stopPoll();
          this.scanning = false;
          if (status === "SUCCESS") {
            const result = res.data.result || {};
            this.$message.success(
              `扫描完成：对象 ${result.objectCount || 0} 个，属性 ${result.propertyCount || 0} 个`
            );
            this.currentPage = 1;
            await this.loadPage();
          } else {
            this.$message.error(res.data.errorMessage || "扫描失败");
          }
        }
      } catch (e) {
        console.error("查询扫描进度失败", e);
      }
    },
    handleProgressClosed() {
      this.stopPoll();
      this.scanning = false;
    },
    handleClear() {
      if (!this.dsId) {
        this.$message.warning("缺少数据源ID");
        return;
      }
      this.$confirm(
        "将清空当前数据源的全部扫描结果（含已补充的描述/枚举），是否继续？",
        "清空结果",
        { confirmButtonText: "确定清空", cancelButtonText: "取消", type: "warning" }
      )
        .then(async () => {
          try {
            this.clearing = true;
            const ok = await this.doClear();
            if (ok) {
              this.$message.success("已清空扫描结果");
            }
          } catch (e) {
            console.error("清空失败", e);
          } finally {
            this.clearing = false;
          }
        })
        .catch(() => {});
    },
    handleRescan() {
      if (!this.dsId) {
        this.$message.warning("缺少数据源ID");
        return;
      }
      this.$confirm(
        "将先清空现有结果，再重新扫描（人工补充内容也会丢失），是否继续？",
        "重新开始扫描",
        { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" }
      )
        .then(async () => {
          try {
            this.clearing = true;
            const cleared = await this.doClear();
            this.clearing = false;
            if (!cleared) {
              return;
            }
            await this.startAsyncScan();
          } catch (e) {
            console.error("重新扫描失败", e);
            this.clearing = false;
            this.scanning = false;
          }
        })
        .catch(() => {});
    },
    async handleScan() {
      if (!this.dsId) {
        this.$message.warning("缺少数据源ID");
        return;
      }
      await this.startAsyncScan();
    },
    handleCurrentChange(val) {
      this.currentPage = val;
      this.loadPage();
    },
    handleDetail(row) {
      this.currentObjectId = row.id;
      this.detailVisible = true;
    },
    handleDetailUpdated() {
      this.loadPage();
    },
    handleBack() {
      this.$router.back();
    }
  }
};
</script>

<style scoped lang="scss">
.el-card {
  border: 0;
}
.scan-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.scan-title {
  font-size: 14px;
  .label {
    color: #646a73;
    margin-right: 6px;
  }
  .value {
    color: #1f2329;
    font-weight: 600;
  }
}
.mt-4 {
  margin-top: 16px;
}
.flex-row-reverse {
  display: flex;
  justify-content: flex-end;
}
</style>
