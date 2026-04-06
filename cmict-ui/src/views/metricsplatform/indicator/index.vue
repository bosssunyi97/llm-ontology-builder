<!-- 指标定义（Vue2 版） -->
<template>
  <div class="app-container indicator-definition">
    <el-row :gutter="12" style="flex-wrap: nowrap; display: flex; height: 100%;">
      <!-- 左侧：所属主题树 -->
      <el-col :style="{ width: '220px', flexShrink: 0 }">
        <el-card class="box-card left-tree-card" style="height: 100%; min-height: 600px;">
          <div slot="header" class="left-tree-header">
            <span>所属主题</span>
          </div>
          <el-input
            v-model="catalogFilterText"
            placeholder="搜索主题"
            size="small"
            clearable
            prefix-icon="el-icon-search"
            style="margin-bottom: 10px;"
          />
          <el-tree
            ref="catalogTree"
            :data="catalogOptions"
            :props="treeProps"
            :filter-node-method="filterCatalogNode"
            :default-expand-all="true"
            highlight-current
            node-key="id"
            @node-click="handleCatalogClick"
            style="overflow-y: auto;"
          />
        </el-card>
      </el-col>

      <!-- 右侧：搜索 + 表格 -->
      <el-col style="flex: 1; min-width: 0;">
        <el-card class="box-card">
          <el-form
            ref="queryForm"
            :model="queryParams"
            size="small"
            :inline="true"
            v-show="showSearch"
            label-width="80px"
          >
            <el-form-item label="指标名称" prop="metricName">
              <el-input
                v-model="queryParams.metricName"
                placeholder="请输入指标名称"
                clearable
                style="width: 200px"
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>

            <el-form-item label="数据来源" prop="dataSource">
              <el-select v-model="queryParams.dataSource" placeholder="请选择" clearable style="width: 160px">
                <el-option v-for="item in dataSourceEnum" :key="item.code" :label="item.name" :value="item.code" />
              </el-select>
            </el-form-item>

            <el-form-item label="指标类型" prop="metricType">
              <el-select v-model="queryParams.metricType" placeholder="请选择" clearable style="width: 160px">
                <el-option v-for="item in metricTypeEnum" :key="item.code" :label="item.name" :value="item.code" />
              </el-select>
            </el-form-item>

            <el-form-item label="创建时间" prop="dateRange">
              <el-date-picker
                v-model="dateRange"
                style="width: 220px"
                value-format="yyyy-MM-dd"
                type="daterange"
                range-separator="-"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
              <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-form>

          <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
        </el-card>

        <el-card class="box-card" style="margin-top: 12px;">
          <!-- 当前所属主题提示 -->
          <div v-if="currentCatalogName" class="current-catalog-tag" style="margin-bottom: 8px;">
            <el-tag type="info" closable @close="clearCatalog">
              主题：{{ currentCatalogName }}
            </el-tag>
          </div>

          <el-row :gutter="10" class="mb8">
            <el-col :span="1.5">
              <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd">新增</el-button>
            </el-col>
            <el-col :span="1.5">
              <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleBatchDelete">删除</el-button>
            </el-col>
          </el-row>

          <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column label="指标名称" prop="metricName" :show-overflow-tooltip="true" />
            <el-table-column label="指标定义" prop="metricDefinition" :show-overflow-tooltip="true" />
            <el-table-column label="指标数据来源" prop="dataSourceName" width="140" :show-overflow-tooltip="true" />
            <el-table-column label="指标类型" prop="metricTypeName" width="120" />
            <el-table-column label="创建时间" prop="createTime" width="160" />
            <el-table-column label="操作" align="center" width="180" fixed="right">
              <template slot-scope="scope">
                <el-button size="mini" type="text" icon="el-icon-view" @click="handleView(scope.row)">详情</el-button>
                <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row)">编辑</el-button>
                <el-button size="mini" type="text" icon="el-icon-delete" style="color:#f56c6c" @click="handleDelete(scope.row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <pagination
            v-show="total > 0"
            :total="total"
            :page.sync="queryParams.pageNum"
            :limit.sync="queryParams.pageSize"
            @pagination="getList"
          />
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增/编辑/详情弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogOpen" width="600px" append-to-body @close="handleDialogClose">
      <crud-form
        ref="crudFormRef"
        :mode="dialogMode"
        :catalogOptions="catalogOptions"
        :dataSourceEnum="dataSourceEnum"
        :metricTypeEnum="metricTypeEnum"
      />
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogOpen = false">{{ dialogMode === 'view' ? '关闭' : '取消' }}</el-button>
        <el-button v-if="dialogMode !== 'view'" type="primary" :loading="dialogSubmitting" @click="submitDialog">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import CrudForm from "./components/crud-form.vue";
import {
  metricPage,
  metricAdd,
  metricUpdate,
  metricDetail,
  metricDelete,
  metricDataSourceEnums,
  metricTypeEnums
} from "./api";
import { getCatalogTreeApi } from "./catalogApi";

export default {
  name: "IndicatorDefinition",
  components: { CrudForm },
  data() {
    return {
      showSearch: true,
      loading: false,
      list: [],
      total: 0,
      ids: [],
      multiple: true,

      // 枚举/树
      dataSourceEnum: [],
      metricTypeEnum: [],
      catalogOptions: [],

      // 左侧树
      catalogFilterText: "",
      currentCatalogName: "",
      treeProps: {
        label: "catalogName",
        children: "children"
      },

      // 查询
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        catalogId: null,
        metricName: "",
        dataSource: "",
        metricType: "",
        startTime: "",
        endTime: ""
      },

      // 弹窗
      dialogOpen: false,
      dialogMode: "add", // add | update | view
      dialogTitle: "",
      dialogSubmitting: false
    };
  },
  watch: {
    catalogFilterText(val) {
      if (this.$refs.catalogTree) {
        this.$refs.catalogTree.filter(val);
      }
    }
  },
  created() {
    this.init();
  },
  methods: {
    async init() {
      await this.getCatalogTree();
      await this.getEnums();
      this.getList();
    },

    filterCatalogNode(value, data) {
      if (!value) return true;
      return (data.catalogName || "").indexOf(value) !== -1;
    },

    handleCatalogClick(node) {
      this.queryParams.catalogId = node.id;
      this.currentCatalogName = node.catalogName;
      this.queryParams.pageNum = 1;
      this.getList();
    },

    clearCatalog() {
      this.queryParams.catalogId = null;
      this.currentCatalogName = "";
      if (this.$refs.catalogTree) {
        this.$refs.catalogTree.setCurrentKey(null);
      }
      this.queryParams.pageNum = 1;
      this.getList();
    },

    async getCatalogTree() {
      try {
        const res = await getCatalogTreeApi();
        if (res && res.code === 200) {
          this.catalogOptions = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取主题目录树失败", e);
      }
    },

    async getEnums() {
      try {
        const [typeRes, dsRes] = await Promise.all([
          metricTypeEnums(),
          metricDataSourceEnums()
        ]);
        if (typeRes && typeRes.code === 200) {
          this.metricTypeEnum = typeRes.data || [];
        }
        if (dsRes && dsRes.code === 200) {
          this.dataSourceEnum = dsRes.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取枚举失败", e);
      }
    },

    buildQueryParams() {
      const p = Object.assign({}, this.queryParams);
      if (this.dateRange && this.dateRange.length === 2) {
        p.startTime = this.dateRange[0];
        p.endTime = this.dateRange[1];
      }
      p.currentPage = p.pageNum;
      return p;
    },

    async getList() {
      try {
        this.loading = true;
        const res = await metricPage(this.buildQueryParams());
        if (res && res.code === 200) {
          const data = res.data || {};
          this.list = data.records || data.list || [];
          this.total = Number(data.total || data.totalCount || 0);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("查询指标定义失败", e);
      } finally {
        this.loading = false;
      }
    },

    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },

    resetQuery() {
      this.dateRange = [];
      this.queryParams.catalogId = null;
      this.queryParams.metricName = "";
      this.queryParams.dataSource = "";
      this.queryParams.metricType = "";
      this.queryParams.startTime = "";
      this.queryParams.endTime = "";
      this.queryParams.pageNum = 1;
      this.currentCatalogName = "";
      if (this.$refs.catalogTree) {
        this.$refs.catalogTree.setCurrentKey(null);
      }
      if (this.$refs.queryForm) {
        this.$refs.queryForm.clearValidate();
      }
      this.getList();
    },

    handleSelectionChange(selection) {
      this.ids = (selection || []).map(item => item.id);
      this.multiple = !this.ids.length;
    },

    handleAdd() {
      this.dialogMode = "add";
      this.dialogTitle = "新增指标";
      this.dialogOpen = true;
      this.$nextTick(() => {
        if (this.$refs.crudFormRef) this.$refs.crudFormRef.reset();
      });
    },

    async handleEdit(row) {
      this.dialogMode = "update";
      this.dialogTitle = "编辑指标";
      this.dialogOpen = true;
      await this.fillDetail(row);
    },

    async handleView(row) {
      this.dialogMode = "view";
      this.dialogTitle = "指标详情";
      this.dialogOpen = true;
      await this.fillDetail(row);
    },

    async fillDetail(row) {
      try {
        const res = await metricDetail({ id: row.id });
        if (res && res.code === 200) {
          this.$nextTick(() => {
            if (this.$refs.crudFormRef) {
              this.$refs.crudFormRef.initData(res.data);
            }
          });
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取指标详情失败", e);
      }
    },

    handleDialogClose() {
      this.dialogSubmitting = false;
    },

    submitDialog() {
      if (!this.$refs.crudFormRef) return;
      this.$refs.crudFormRef.validate(async valid => {
        if (!valid) return;

        const payload = Object.assign({}, this.$refs.crudFormRef.submitForm);
        try {
          this.dialogSubmitting = true;
          const api = this.dialogMode === "add" ? metricAdd : metricUpdate;
          const res = await api(payload);
          if (res && res.code === 200) {
            this.$message.success(this.dialogMode === "add" ? "新增成功" : "编辑成功");
            this.dialogOpen = false;
            this.getList();
          }
        } catch (e) {
          // eslint-disable-next-line no-console
          console.error("提交指标失败", e);
        } finally {
          this.dialogSubmitting = false;
        }
      });
    },

    handleDelete(row) {
      this.$confirm("确定要删除该指标吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => this.doDelete([row.id]))
        .catch(() => {});
    },

    handleBatchDelete() {
      if (!this.ids.length) return;
      this.$confirm("确定要删除选中的指标吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => this.doDelete(this.ids))
        .catch(() => {});
    },

    async doDelete(idList) {
      try {
        const res = await metricDelete({ idList: (idList || []).map(String) });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.queryParams.pageNum = 1;
          this.getList();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("删除指标失败", e);
      }
    }
  }
};
</script>

<style scoped>
.indicator-definition .box-card {
  border: 0;
}
.left-tree-card {
  border: 1px solid #e4e7ed !important;
}
.left-tree-header {
  font-weight: 600;
  color: #303133;
}
.current-catalog-tag {
  display: flex;
  align-items: center;
}
</style>
