<!-- 数据开放管理 - 服务目录（Vue2 版） -->
<template>
  <div class="service-directory-container">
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
            <span class="label">服务ID：</span>
            <el-input v-model="searchForm.apiCode" placeholder="服务编码" class="input-item" clearable />
          </div>
          <div class="form-item">
            <span class="label">服务名称：</span>
            <el-input v-model="searchForm.apiName" placeholder="服务名称" class="input-item" clearable />
          </div>
          <div class="form-item">
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </div>
        </div>
      </el-card>

      <el-card class="box-card" style="margin-top:15px;">
        <!-- 表格 -->
        <el-table v-loading="tableLoading" :data="tableData" border @selection-change="handleSelectionChange">
          <el-table-column prop="apiName" label="服务名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="dsName" label="数据源" min-width="120" />
          <el-table-column prop="createTime" label="创建时间" min-width="180" />
          <el-table-column prop="disabled" label="发布状态" min-width="110">
            <template slot-scope="scope">
              <el-switch
                v-model="scope.row.disabled"
                :active-value="0"
                :inactive-value="1"
                active-text="启用"
                inactive-text="禁用"
                @change="val => handleStatusChange(val, scope.row)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="handleConfig(scope.row)">服务权限</el-button>
              <el-button type="text" size="mini" @click="handleShowDoc(scope.row)">调用文档</el-button>
              <el-button type="text" size="mini" @click="handlePreview(scope.row)">预览</el-button>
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

    <!-- 服务权限弹窗 -->
    <service-auth-dialog
      :visible.sync="authDialogVisible"
      :service-info="currentService"
    />

    <!-- 调用文档弹窗 -->
    <service-doc-dialog
      :visible.sync="docDialogVisible"
      :service-info="currentService"
    />

    <!-- 预览弹窗 -->
    <preview-dialog
      :visible.sync="previewVisible"
      :service-data="previewData"
    />
  </div>
</template>

<script>
import ServiceAuthDialog from "./components/ServiceAuthDialog.vue";
import ServiceDocDialog from "./components/ServiceDocDialog.vue";
import PreviewDialog from "./components/PreviewDialog.vue";
import {
  getDirectoryApi,
  getServiceDataApi,
  getServiceDetailApi,
  enableServiceApi,
  disableServiceApi
} from "./api";

export default {
  name: "ServiceDirectory",
  components: { ServiceAuthDialog, ServiceDocDialog, PreviewDialog },
  data() {
    return {
      // 左侧树
      treeFilterText: "",
      directoryTreeData: [],
      directoryTreeLoading: false,
      currentNode: null,

      // 搜索
      searchForm: {
        apiCode: "",
        apiName: ""
      },

      // 表格
      tableData: [],
      tableLoading: false,
      selectedRows: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,

      // 服务权限弹窗
      authDialogVisible: false,
      // 调用文档弹窗
      docDialogVisible: false,
      // 预览弹窗
      previewVisible: false,

      // 当前操作行
      currentService: {
        id: "",
        apiName: "",
        apiCode: "",
        dsName: "",
        createTime: "",
        disabled: 1
      },
      previewData: {
        id: "",
        apiName: "",
        apiCode: "",
        dpiURL: "",
        requestMethod: "",
        params: [],
        response: null,
        key: "",
        resultType: ""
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
    this.fetchData();
  },
  methods: {
    filterTreeNode(value, data) {
      if (!value) return true;
      return (data.label || "").indexOf(value) !== -1;
    },

    async fetchDirectoryTree() {
      this.directoryTreeLoading = true;
      try {
        const res = await getDirectoryApi();
        if (res && res.code === 200) {
          this.directoryTreeData = this.transformTree(res.data || []);
        }
      } catch (e) {
        console.error("获取目录树失败", e);
      } finally {
        this.directoryTreeLoading = false;
      }
    },

    transformTree(list) {
      return (list || []).map(item => ({
        id: item.id || "",
        label: item.catalogName || item.label || "",
        parentId: item.parentId,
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
          ...this.searchForm,
          currentPage: this.currentPage,
          pageSize: this.pageSize,
          catalogId: this.currentNode ? this.currentNode.id : undefined
        };
        const res = await getServiceDataApi(params);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.tableData = data.records || [];
          this.total = Number(data.total || data.totalCount || 0);
        }
      } catch (e) {
        console.error("获取服务列表失败", e);
      } finally {
        this.tableLoading = false;
      }
    },

    handleSearch() {
      this.currentPage = 1;
      this.fetchData();
    },

    resetSearch() {
      this.searchForm.apiCode = "";
      this.searchForm.apiName = "";
      this.handleSearch();
    },

    handleSelectionChange(rows) {
      this.selectedRows = rows;
    },

    handleSizeChange(val) {
      this.pageSize = val;
      this.fetchData();
    },

    handleCurrentChange(val) {
      this.currentPage = val;
      this.fetchData();
    },

    handleConfig(row) {
      this.currentService = Object.assign({}, row);
      this.authDialogVisible = true;
    },

    handleShowDoc(row) {
      this.currentService = Object.assign({}, row);
      this.docDialogVisible = true;
    },

    async handlePreview(row) {
      try {
        const res = await getServiceDetailApi({ id: row.id });
        if (res && res.code === 200) {
          const d = res.data || {};
          this.previewData = {
            id: row.id,
            apiName: d.apiName,
            apiCode: d.apiCode,
            dpiURL: d.dpiURL,
            requestMethod: d.requestMethod,
            resultType: d.resultType,
            params: (d.params || []).map(p => ({ name: p.paramField, value: "" })),
            response: null,
            key: d.key || ""
          };
          this.previewVisible = true;
        }
      } catch (e) {
        console.error("获取服务详情失败", e);
        this.$message.error("获取服务详情失败");
      }
    },

    async handleStatusChange(newVal, row) {
      const actionText = newVal === 1 ? "禁用" : "启用";
      try {
        await this.$confirm(`确定要${actionText}该服务吗？`, "提示", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning"
        });
        const api = newVal === 1 ? disableServiceApi : enableServiceApi;
        const res = await api([row.id]);
        if (res && res.code === 200) {
          this.$message.success(`${actionText}成功`);
          this.fetchData();
        } else {
          // 操作失败恢复原值
          row.disabled = newVal === 1 ? 0 : 1;
        }
      } catch (e) {
        row.disabled = newVal === 1 ? 0 : 1;
        if (e !== "cancel") {
          console.error(`${actionText}失败`, e);
          this.$message.error(`${actionText}失败`);
        }
      }
    }
  }
};
</script>

<style scoped>
.service-directory-container {
  display: flex;
  height: calc(100vh - 120px);
}
.left-tree-wrap {
  width: 220px;
  flex-shrink: 0;
}
.left-card {
  height: 100%;
  border: 1px solid #e4e7ed !important;
}
.left-header {
  font-weight: 600;
  color: #303133;
}
.content-area {
  flex: 1;
  min-width: 0;
  padding-left: 12px;
  overflow: auto;
}
.box-card {
  border: 0;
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
  margin-bottom: 8px;
}
.label {
  white-space: nowrap;
  margin-right: 8px;
}
.input-item {
  width: 200px;
}
.pagination-area {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
