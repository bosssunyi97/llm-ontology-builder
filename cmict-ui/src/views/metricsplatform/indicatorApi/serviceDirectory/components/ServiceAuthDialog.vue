<!-- 服务权限弹窗（Vue2 版） -->
<template>
  <el-dialog
    title="服务权限"
    :visible.sync="dialogVisible"
    width="900px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
    @close="handleClose"
  >
    <div class="auth-container">
      <!-- 服务信息 -->
      <div class="service-info">
        <div class="info-item">
          <span class="label">服务名称：</span>
          <span>{{ serviceInfo.apiName }}</span>
        </div>
        <div class="info-item">
          <span class="label">服务ID：</span>
          <span>{{ serviceInfo.apiCode }}</span>
        </div>
      </div>

      <!-- 搜索区域 -->
      <div class="search-area">
        <div class="search-form">
          <div class="form-item">
            <span class="label">姓名：</span>
            <el-input v-model="searchForm.nickName" placeholder="请输入姓名" class="input-item" clearable />
          </div>
          <div class="form-item">
            <span class="label">用户名：</span>
            <el-input v-model="searchForm.userAccount" placeholder="请输入用户名" class="input-item" clearable />
          </div>
          <div class="form-item">
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </div>

      <!-- 表格 -->
      <div class="table-area">
        <el-table v-loading="tableLoading" :data="tableData" border>
          <el-table-column prop="nickName" label="姓名" />
          <el-table-column prop="userAccount" label="用户名" />
          <el-table-column prop="orgNames" label="部门" />
          <el-table-column prop="roleNames" label="角色" />
          <el-table-column prop="postNames" label="职务" />
          <el-table-column prop="phone" label="联系电话" />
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
    </div>
  </el-dialog>
</template>

<script>
import { getUserListByApiIdApi } from "../api";

export default {
  name: "ServiceAuthDialog",
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    serviceInfo: {
      type: Object,
      default: () => ({})
    }
  },
  data() {
    return {
      searchForm: {
        userAccount: "",
        nickName: ""
      },
      tableData: [],
      tableLoading: false,
      currentPage: 1,
      pageSize: 10,
      total: 0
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
        this.tableData = [];
        this.total = 0;
        this.currentPage = 1;
        this.searchForm.userAccount = "";
        this.searchForm.nickName = "";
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
          apiId: this.serviceInfo.id,
          nickName: this.searchForm.nickName || undefined,
          userAccount: this.searchForm.userAccount || undefined
        };
        const res = await getUserListByApiIdApi(params);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.tableData = data.records || [];
          this.total = Number(data.total || data.totalCount || 0);
        }
      } catch (e) {
        console.error("获取授权用户列表失败", e);
      } finally {
        this.tableLoading = false;
      }
    },
    handleSearch() {
      this.currentPage = 1;
      this.fetchData();
    },
    handleReset() {
      this.searchForm.userAccount = "";
      this.searchForm.nickName = "";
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
    handleClose() {
      this.dialogVisible = false;
    }
  }
};
</script>

<style scoped>
.auth-container { padding: 0 20px; }
.service-info {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
}
.info-item { display: flex; margin-bottom: 10px; }
.info-item:last-child { margin-bottom: 0; }
.label { font-weight: bold; margin-right: 10px; min-width: 80px; }
.search-area { margin-bottom: 20px; }
.search-form { display: flex; flex-wrap: wrap; align-items: center; }
.form-item { display: flex; align-items: center; margin-right: 20px; margin-bottom: 8px; }
.input-item { width: 200px; }
.table-area { margin-bottom: 20px; }
.pagination-area { display: flex; justify-content: flex-end; }
</style>
