<!-- 服务日志管理（Vue2 版） -->
<template>
  <div class="service-log-container">
    <!-- 左侧目录树 -->
    <div class="left-tree-wrap">
      <el-card class="box-card left-card" body-style="padding:10px;">
        <div slot="header" class="left-header">服务目录</div>
        <el-input
          v-model="treeFilterText"
          placeholder="搜索目录"
          size="small"
          clearable
          prefix-icon="el-icon-search"
          style="margin-bottom:8px;"
        />
        <el-tree
          ref="directoryTree"
          :data="directoryTreeData"
          :props="{ label: 'label', children: 'children' }"
          :filter-node-method="filterTreeNode"
          :default-expand-all="true"
          highlight-current
          node-key="id"
          @node-click="handleNodeClick"
        />
      </el-card>
    </div>

    <!-- 右侧内容区 -->
    <div class="content-area">
      <!-- 搜索区域 -->
      <el-card class="box-card">
        <div class="search-form">
          <div class="form-item">
            <span class="label">服务名称：</span>
            <el-input v-model="searchForm.serviceName" placeholder="服务名称" class="input-item" clearable />
          </div>
          <div class="form-item">
            <span class="label">调用人员：</span>
            <el-input v-model="searchForm.user" placeholder="调用人员" class="input-item" clearable />
          </div>
          <div class="form-item">
            <span class="label">调用时间：</span>
            <el-date-picker
              v-model="searchForm.timeRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd"
              class="date-range"
            />
          </div>
          <div class="form-item">
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </div>
        </div>
      </el-card>

      <!-- 表格 -->
      <el-card class="box-card" style="margin-top:15px;">
        <el-table v-loading="tableLoading" :data="tableData" border>
          <el-table-column prop="serviceName" label="服务名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="startTime" label="服务调用开始时间" min-width="180" />
          <el-table-column prop="endTime" label="服务调用结束时间" min-width="180" />
          <el-table-column prop="duration" label="总耗时" min-width="80" />
          <el-table-column prop="user" label="服务调用人员" min-width="120" />
          <el-table-column prop="ipAddress" label="服务调用IP地址" min-width="150" />
          <el-table-column prop="status" label="调用状态" min-width="100">
            <template slot-scope="scope">
              <el-tag :type="scope.row.status === 'success' ? 'success' : 'danger'">
                {{ scope.row.status === "success" ? "成功" : "失败" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="handleViewDetail(scope.row)">日志详情</el-button>
            </template>
          </el-table-column>
        </el-table>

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
      </el-card>
    </div>

    <!-- 日志详情弹窗 -->
    <log-detail-dialog :visible.sync="detailDialogVisible" :log-data="currentLog" />
  </div>
</template>

<script>
import LogDetailDialog from "./components/LogDetailDialog.vue";
import { getServiceLogListApi, getServiceLogDetailApi, getDirectoryApi } from "./api";

export default {
  name: "ServiceLog",
  components: { LogDetailDialog },
  data() {
    return {
      // 左侧树
      treeFilterText: "",
      directoryTreeData: [],
      currentNode: null,

      // 搜索
      searchForm: {
        serviceName: "",
        user: "",
        timeRange: []
      },

      // 表格
      tableData: [],
      tableLoading: false,
      currentPage: 1,
      pageSize: 10,
      total: 0,

      // 详情弹窗
      detailDialogVisible: false,
      currentLog: {
        createdAt: "",
        duration: 0,
        endTime: "",
        errorMessage: "",
        id: 0,
        ipAddress: "",
        logMessage: "",
        method: "",
        serviceId: "",
        serviceName: "",
        startTime: "",
        status: "",
        user: ""
      }
    };
  },
  watch: {
    treeFilterText(val) {
      if (this.$refs.directoryTree) {
        this.$refs.directoryTree.filter(val);
      }
    }
  },
  created() {
    this.fetchDirectoryTree();
    // 支持从路由参数带入时间范围
    const { startTime, endTime } = this.$route ? (this.$route.query || {}) : {};
    if (startTime && endTime) {
      this.searchForm.timeRange = [startTime, endTime];
    }
    this.fetchData();
  },
  methods: {
    filterTreeNode(value, data) {
      if (!value) return true;
      return (data.label || "").indexOf(value) !== -1;
    },

    async fetchDirectoryTree() {
      try {
        const res = await getDirectoryApi();
        if (res && res.code === 200) {
          this.directoryTreeData = this.transformTree(res.data || []);
        }
      } catch (e) {
        console.error("获取目录树失败", e);
      }
    },

    transformTree(list) {
      return (list || []).map(item => ({
        id: item.id || "",
        label: item.catalogName || item.label || "",
        children: item.children ? this.transformTree(item.children) : undefined
      }));
    },

    handleNodeClick(data) {
      this.currentNode = data;
      this.currentPage = 1;
      this.fetchData();
    },

    async fetchData() {
      this.tableLoading = true;
      try {
        const params = {
          page: this.currentPage,
          size: this.pageSize,
          serviceName: this.searchForm.serviceName || undefined,
          user: this.searchForm.user || undefined,
          startTime: this.searchForm.timeRange && this.searchForm.timeRange[0],
          endTime: this.searchForm.timeRange && this.searchForm.timeRange[1],
          folderId: this.currentNode ? this.currentNode.id : ""
        };
        const res = await getServiceLogListApi(params);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.tableData = data.records || [];
          this.total = Number(data.total || data.totalCount || 0);
        }
      } catch (e) {
        console.error("获取日志列表失败", e);
        this.$message.error("获取日志列表失败");
      } finally {
        this.tableLoading = false;
      }
    },

    handleSearch() {
      this.currentPage = 1;
      this.fetchData();
    },

    resetSearch() {
      this.searchForm.serviceName = "";
      this.searchForm.user = "";
      this.searchForm.timeRange = [];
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

    async handleViewDetail(row) {
      try {
        const res = await getServiceLogDetailApi(String(row.id));
        if (res && res.code === 200) {
          this.currentLog = res.data || {};
          this.detailDialogVisible = true;
        }
      } catch (e) {
        console.error("获取日志详情失败", e);
        this.$message.error("获取日志详情失败");
      }
    }
  }
};
</script>

<style scoped>
.service-log-container { display: flex; height: calc(100vh - 120px); }
.left-tree-wrap { width: 220px; flex-shrink: 0; }
.left-card { height: 100%; border: 1px solid #e4e7ed !important; }
.left-header { font-weight: 600; color: #303133; }
.content-area { flex: 1; min-width: 0; padding-left: 12px; overflow: auto; }
.box-card { border: 0; }
.search-form { display: flex; flex-wrap: wrap; align-items: center; }
.form-item { display: flex; align-items: center; margin-right: 20px; margin-bottom: 8px; }
.label { white-space: nowrap; margin-right: 8px; }
.input-item { width: 200px; }
.date-range { width: 340px; }
.pagination-area { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
