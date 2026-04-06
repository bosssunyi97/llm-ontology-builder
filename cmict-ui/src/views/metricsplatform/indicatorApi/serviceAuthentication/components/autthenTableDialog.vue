<!-- 权限配置弹窗（Vue2 版） -->
<template>
  <el-dialog
    title="权限配置"
    :visible.sync="dialogVisible"
    width="800px"
    :close-on-click-modal="false"
    append-to-body
    @close="onClose"
  >
    <!-- 搜索区域 -->
    <div class="search-area">
      <div class="search-form">
        <div class="form-item">
          <span class="label">服务名称：</span>
          <el-input v-model="searchForm.apiName" clearable placeholder="服务名称" class="input-item" />
        </div>
        <div class="form-item">
          <span class="label">服务ID：</span>
          <el-input v-model="searchForm.apiId" clearable placeholder="服务ID" class="input-item" />
        </div>
        <div class="form-item">
          <span class="label">配置状态：</span>
          <el-select v-model="searchForm.configFlag" clearable placeholder="请选择" class="input-item" @change="fetchData">
            <el-option label="全部" :value="null" />
            <el-option label="已配置" :value="1" />
            <el-option label="未配置" :value="0" />
          </el-select>
        </div>
        <div class="form-item">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
      </div>
    </div>

    <!-- 表格 -->
    <div class="table-area">
      <el-table
        ref="tableRef"
        v-loading="tableLoading"
        :data="tableData"
        border
        row-key="apiId"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" :reserve-selection="true" />
        <el-table-column prop="apiName" label="服务名称" min-width="150" />
        <el-table-column prop="dsName" label="数据源" min-width="150" />
        <el-table-column prop="apiCreateTime" label="创建时间" min-width="180" />
        <el-table-column prop="releaseFlag" label="发布状态" min-width="100">
          <template slot-scope="scope">
            <el-tag :type="scope.row.releaseFlag === 1 ? 'success' : 'danger'">
              {{ scope.row.releaseFlag === 1 ? "已发布" : "保存" }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 分页 -->
    <div class="pagination-area">
      <el-pagination
        :current-page="currentPage"
        :page-size="pageSize"
        :page-sizes="[10, 20, 30, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <div slot="footer">
      <el-button @click="onClose">取消</el-button>
      <el-button type="primary" @click="onSubmit">提交</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { getApiListApi, configUserApiApi } from "../api";

export default {
  name: "AuthenTableDialog",
  props: {
    visible: { type: Boolean, default: false },
    userId: { type: Number, default: 0 }
  },
  data() {
    return {
      searchForm: {
        apiName: "",
        apiId: "",
        configFlag: null
      },
      tableData: [],
      tableLoading: false,
      currentPage: 1,
      pageSize: 10,
      total: 0,
      selectedRows: []
    };
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    }
  },
  watch: {
    visible(val) {
      if (val) {
        this.fetchData();
      } else {
        this.selectedRows = [];
        this.$nextTick(() => {
          if (this.$refs.tableRef) this.$refs.tableRef.clearSelection();
        });
      }
    }
  },
  methods: {
    async fetchData() {
      this.tableLoading = true;
      try {
        const params = {
          currentPage: this.currentPage,
          pageSize: this.pageSize,
          apiName: this.searchForm.apiName || undefined,
          apiId: this.searchForm.apiId || undefined,
          configFlag: this.searchForm.configFlag != null ? this.searchForm.configFlag : undefined,
          userId: this.userId
        };
        const res = await getApiListApi(params);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.tableData = data.records || [];
          this.total = Number(data.total || data.totalCount || 0);
          // 回显已配置的行
          this.$nextTick(() => {
            this.tableData.forEach(item => {
              if (item.configFlag === 1 && this.$refs.tableRef) {
                this.$refs.tableRef.toggleRowSelection(item, true);
              }
            });
          });
        }
      } catch (e) {
        console.error("获取API列表失败", e);
        this.$message.error("获取API列表失败");
      } finally {
        this.tableLoading = false;
      }
    },
    handleSearch() {
      this.currentPage = 1;
      this.fetchData();
    },
    resetSearch() {
      this.searchForm.apiName = "";
      this.searchForm.apiId = "";
      this.searchForm.configFlag = null;
      this.handleSearch();
    },
    handleSizeChange(val) {
      this.pageSize = val;
      this.fetchData();
    },
    handleCurrentChange(val) {
      this.currentPage = val;
      this.fetchData();
    },
    handleSelectionChange(val) {
      this.selectedRows = val;
    },
    onClose() {
      this.searchForm = { apiName: "", apiId: "", configFlag: null };
      this.selectedRows = [];
      this.$emit("closeSetDialog", false);
    },
    async onSubmit() {
      if (!this.selectedRows.length) {
        this.$message.warning("请选择要配置的API");
        return;
      }
      try {
        const params = {
          apiIds: this.selectedRows.map(row => row.apiId),
          userId: this.userId
        };
        const res = await configUserApiApi(params);
        if (res && res.code === 200) {
          this.$message.success("配置成功");
          this.$emit("submitSetData", this.selectedRows);
          this.onClose();
        }
      } catch (e) {
        console.error("配置失败", e);
        this.$message.error("配置失败");
      }
    }
  }
};
</script>

<style scoped>
.search-area { padding: 0 0 16px; }
.search-form { display: flex; flex-wrap: wrap; align-items: center; }
.form-item { display: flex; align-items: center; margin-right: 20px; margin-bottom: 10px; }
.label { white-space: nowrap; margin-right: 8px; }
.input-item { width: 200px; }
.table-area { margin-bottom: 16px; }
.pagination-area { display: flex; justify-content: flex-end; margin-bottom: 8px; }
</style>
