<!-- 指标数据挂接（Vue2 版） -->
<template>
  <div class="app-container indicator-databinding">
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

            <el-form-item label="指标类型" prop="indicatorType">
              <el-select v-model="queryParams.indicatorType" placeholder="请选择" clearable style="width: 160px">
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

          <el-table v-loading="loading" :data="list">
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column label="指标名称" prop="metricName" :show-overflow-tooltip="true" />
            <el-table-column label="指标定义" prop="metricDefinition" :show-overflow-tooltip="true" />
            <el-table-column label="指标数据来源" prop="dataSourceName" width="140" :show-overflow-tooltip="true" />
            <el-table-column label="指标类型" prop="metricTypeName" width="120" />
            <el-table-column label="指标结果值" width="160">
              <template slot-scope="scope">
                <span
                  v-if="scope.row.dataSource === 'MANUAL_INPUT' && scope.row.metricType === 'SINGLE_LEVEL'"
                >{{ scope.row.inputValue }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" prop="createTime" width="160" />
            <el-table-column label="挂接状态" prop="hookStatusName" width="100" />
            <el-table-column label="操作" align="center" width="200" fixed="right">
              <template slot-scope="scope">
                <el-button size="mini" type="text" icon="el-icon-view" @click="handleView(scope.row)">详情</el-button>
                <el-button
                  size="mini"
                  type="text"
                  icon="el-icon-link"
                  :disabled="isBindDisabled(scope.row)"
                  @click="handleBind(scope.row)"
                >数据挂接</el-button>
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

    <!-- 详情/挂接弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogOpen" width="860px" append-to-body @close="handleDialogClose">
      <data-form
        ref="dataFormRef"
        :mode="dialogMode"
        :catalogOptions="catalogOptions"
        :dataSourceEnum="dataSourceEnum"
        :metricTypeEnum="metricTypeEnum"
      />
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogOpen = false">{{ dialogMode === 'view' ? '关闭' : '取消' }}</el-button>
        <template v-if="dialogMode !== 'view'">
          <el-button type="primary" :loading="dialogSubmitting" @click="submitBind(0)">发布服务接口</el-button>
          <el-button type="primary" :loading="dialogSubmitting" @click="submitBind(1)">确定</el-button>
        </template>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import DataForm from "./components/data-form.vue";
import {
  databindingPage,
  databindingDetail,
  databindingAdd,
  databindingUpdate,
  metricDataSourceEnums,
  metricTypeEnums
} from "./api";
import { getCatalogTreeApi } from "./catalogApi";
import { encryptedCode } from "@/utils/sm4";

export default {
  name: "IndicatorDataBinding",
  components: { DataForm },
  data() {
    return {
      showSearch: true,
      loading: false,
      list: [],
      total: 0,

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
        indicatorType: "",
        createdStartTime: "",
        createdEndTime: ""
      },

      // 弹窗
      dialogOpen: false,
      dialogMode: "view", // view | update
      dialogTitle: "",
      dialogSubmitting: false,
      currentRow: null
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
        p.createdStartTime = this.dateRange[0];
        p.createdEndTime = this.dateRange[1];
      }
      p.currentPage = p.pageNum;
      return p;
    },

    async getList() {
      try {
        this.loading = true;
        const res = await databindingPage(this.buildQueryParams());
        if (res && res.code === 200) {
          const data = res.data || {};
          this.list = data.records || data.list || [];
          this.total = Number(data.total || data.totalCount || 0);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("查询数据挂接列表失败", e);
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
      this.queryParams.indicatorType = "";
      this.queryParams.createdStartTime = "";
      this.queryParams.createdEndTime = "";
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

    isBindDisabled(row) {
      return row && row.dataSource === "MANUAL_INPUT" && row.metricType === "MULTI_LEVEL";
    },

    async handleView(row) {
      this.dialogMode = "view";
      this.dialogTitle = "数据挂接详情";
      this.dialogOpen = true;
      this.currentRow = row;
      await this.fillDetail(row);
    },

    async handleBind(row) {
      if (this.isBindDisabled(row)) return;
      this.dialogMode = "update";
      this.dialogTitle = "数据挂接";
      this.dialogOpen = true;
      this.currentRow = row;
      await this.fillDetail(row);
    },

    async fillDetail(row) {
      try {
        const res = await databindingDetail({ id: row.id });
        if (res && res.code === 200) {
          this.$nextTick(() => {
            if (this.$refs.dataFormRef) {
              this.$refs.dataFormRef.initData(res.data);
            }
          });
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取数据挂接详情失败", e);
      }
    },

    handleDialogClose() {
      this.dialogSubmitting = false;
      this.currentRow = null;
    },

    submitBind(submitType) {
      if (!this.$refs.dataFormRef) return;
      this.$refs.dataFormRef.validate(async valid => {
        if (!valid) return;

        const formData = Object.assign({}, this.$refs.dataFormRef.submitForm);
        formData.disabled = submitType;
        if (formData.dataApiDetails) {
          delete formData.dataApiDetails;
        }

        if (formData.executedSql) {
          formData.executedSql = encryptedCode(formData.executedSql);
        }
        if (formData.countSql) {
          formData.countSql = encryptedCode(formData.countSql);
        }

        const isUnHook =
          (this.currentRow && this.currentRow.hookStatusName === "未挂接") ||
          formData.hookStatus !== "HOOK";

        try {
          this.dialogSubmitting = true;
          const api = isUnHook ? databindingAdd : databindingUpdate;
          const res = await api(formData);
          if (res && res.code === 200) {
            this.$message.success("操作成功");
            this.dialogOpen = false;
            this.getList();
          }
        } catch (e) {
          // eslint-disable-next-line no-console
          console.error("提交数据挂接失败", e);
        } finally {
          this.dialogSubmitting = false;
        }
      });
    }
  }
};
</script>

<style scoped>
.indicator-databinding .box-card {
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
