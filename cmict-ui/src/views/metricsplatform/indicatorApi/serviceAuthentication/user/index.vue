<!-- 服务鉴权管理 - 用户列表页（Vue2 版） -->
<template>
  <div class="app-container">
    <el-row :gutter="20">
      <!-- 左侧部门树（与用户管理保持一致） -->
      <el-col :span="4" :xs="24">
        <div class="head-container">
          <el-input
            v-model="deptName"
            placeholder="请输入部门名称"
            clearable
            size="small"
            prefix-icon="el-icon-search"
            style="margin-bottom: 20px"
          />
        </div>
        <div class="head-container">
          <el-tree
            ref="deptTree"
            :data="deptOptions"
            :props="defaultProps"
            :expand-on-click-node="false"
            :filter-node-method="filterNode"
            node-key="id"
            default-expand-all
            highlight-current
            @node-click="handleNodeClick"
          />
        </div>
      </el-col>

      <!-- 右侧内容区 -->
      <el-col :span="20" :xs="24">
        <!-- 搜索区域 -->
        <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px">
          <el-form-item label="姓名" prop="nickName">
            <el-input
              v-model="queryParams.nickName"
              placeholder="请输入姓名"
              clearable
              style="width: 200px"
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
          <el-form-item label="用户名" prop="userName">
            <el-input
              v-model="queryParams.userName"
              placeholder="请输入用户名"
              clearable
              style="width: 200px"
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
            <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <!-- 表格 -->
        <el-table v-loading="loading" :data="tableData" border style="width:100%">
          <el-table-column prop="nickName" label="姓名" min-width="120" :show-overflow-tooltip="true" />
          <el-table-column prop="userName" label="用户名" min-width="120" :show-overflow-tooltip="true" />
          <el-table-column prop="phonenumber" label="联系电话" min-width="130" />
          <el-table-column prop="dept.deptName" label="所属部门" min-width="130" :show-overflow-tooltip="true" />
          <el-table-column label="状态" min-width="80" align="center">
            <template slot-scope="scope">
              <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                {{ scope.row.status === '0' ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="handleSetAuthentication(scope.row)">配置权限</el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <pagination
          v-show="total > 0"
          :total="total"
          :page.sync="queryParams.pageNum"
          :limit.sync="queryParams.pageSize"
          @pagination="fetchData"
        />
      </el-col>
    </el-row>

    <!-- 权限配置弹窗 -->
    <authen-table-dialog
      v-if="authDialogVisible"
      :visible="authDialogVisible"
      :user-id="currentUserId"
      @closeSetDialog="onCloseDialog"
      @submitSetData="onSubmitSetData"
    />
  </div>
</template>

<script>
import { deptTreeSelect, listUser } from "@/api/system/user";
import AuthenTableDialog from "../components/autthenTableDialog.vue";

export default {
  name: "ServiceAuthentication",
  components: { AuthenTableDialog },
  data() {
    return {
      loading: false,
      // 部门树
      deptOptions: [],
      deptName: "",
      defaultProps: {
        children: "children",
        label: "label"
      },
      // 查询参数（与若依用户管理保持一致）
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        nickName: undefined,
        userName: undefined,
        deptId: undefined
      },
      // 表格
      tableData: [],
      total: 0,
      // 权限配置弹窗
      authDialogVisible: false,
      currentUserId: undefined
    };
  },
  watch: {
    deptName(val) {
      this.$refs.deptTree.filter(val);
    }
  },
  created() {
    this.getDeptTree();
    this.fetchData();
  },
  methods: {
    /** 获取部门树（复用若依接口） */
    getDeptTree() {
      deptTreeSelect().then(res => {
        this.deptOptions = res.data;
      });
    },

    /** 节点过滤 */
    filterNode(value, data) {
      if (!value) return true;
      return data.label.indexOf(value) !== -1;
    },

    /** 点击部门节点 */
    handleNodeClick(data) {
      this.queryParams.deptId = data.id;
      this.queryParams.pageNum = 1;
      this.fetchData();
    },

    /** 查询用户列表（复用若依 listUser 接口） */
    fetchData() {
      this.loading = true;
      listUser(this.queryParams).then(res => {
        this.tableData = res.rows || [];
        this.total = Number(res.total || 0);
      }).finally(() => {
        this.loading = false;
      });
    },

    /** 搜索 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.fetchData();
    },

    /** 重置 */
    resetQuery() {
      this.resetForm("queryForm");
      this.queryParams.deptId = undefined;
      this.$refs.deptTree.setCurrentKey(null);
      this.handleQuery();
    },

    /** 配置权限 */
    handleSetAuthentication(row) {
      this.currentUserId = row.userId;
      this.authDialogVisible = true;
    },

    onCloseDialog() {
      this.currentUserId = undefined;
      this.authDialogVisible = false;
    },

    onSubmitSetData() {
      this.authDialogVisible = false;
    }
  }
};
</script>
