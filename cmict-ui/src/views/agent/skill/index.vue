<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-card class="box-card" style="margin-bottom: 12px;">
      <el-form ref="queryForm" :model="queryParams" size="small" :inline="true" v-show="showSearch">
        <el-form-item label="技能编码" prop="skillCode">
          <el-input
            v-model="queryParams.skillCode"
            placeholder="请输入技能编码"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="技能名称" prop="skillName">
          <el-input
            v-model="queryParams.skillName"
            placeholder="请输入技能名称"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="数据源" prop="dsId">
          <el-select
            v-model="queryParams.dsId"
            placeholder="请选择数据源"
            clearable
            style="width: 200px"
            filterable
          >
            <el-option
              v-for="item in dsOptions"
              :key="item.id"
              :label="item.dsName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="selectedIds.length === 0" @click="handleBatchDelete">批量删除</el-button>
        </el-col>
        <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" style="float: right; margin-bottom: 8px;" />
      </el-row>
    </el-card>

    <!-- 表格区域 -->
    <el-card class="box-card">
      <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="技能编码" prop="skillCode" width="200" :show-overflow-tooltip="true" />
        <el-table-column label="技能名称" prop="skillName" width="220" :show-overflow-tooltip="true" />
        <el-table-column label="技能描述" prop="description" width="220" :show-overflow-tooltip="true" />
        <el-table-column label="数据源名称" prop="dsName" width="160" :show-overflow-tooltip="true" />
        <el-table-column label="技能内容" prop="skillContent" :show-overflow-tooltip="true" />
<!--        <el-table-column label="创建者" prop="createBy" width="120" />-->
        <el-table-column label="更新时间" prop="updateTime" width="160" />
        <el-table-column label="操作" align="center" width="180" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-view" @click="handleDetail(scope.row)">详情</el-button>
            <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button size="mini" type="text" icon="el-icon-delete" style="color: #f56c6c;" @click="handleDelete(scope.row)">删除</el-button>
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

    <!-- 编辑弹窗 -->
    <el-dialog title="编辑技能" :visible.sync="editOpen" width="700px" append-to-body @close="handleEditClose">
      <el-form ref="editForm" :model="editForm" :rules="editRules" label-width="100px" size="small">
        <el-form-item label="技能编码">
          <el-input v-model="editForm.skillCode" disabled />
        </el-form-item>
        <el-form-item label="技能名称" prop="skillName">
          <el-input v-model="editForm.skillName" placeholder="请输入技能名称" clearable />
        </el-form-item>
        <el-form-item label="技能内容" prop="skillContent">
          <el-input
            v-model="editForm.skillContent"
            type="textarea"
            :rows="12"
            placeholder="请输入技能内容（JSON 或文本描述）"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="editOpen = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleEditSubmit">确定</el-button>
      </div>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog title="技能详情" :visible.sync="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border size="small" v-if="detailData">
        <el-descriptions-item label="技能编码">{{ detailData.skillCode }}</el-descriptions-item>
        <el-descriptions-item label="技能名称">{{ detailData.skillName }}</el-descriptions-item>
        <el-descriptions-item label="技能描述"  :span="1">{{ detailData.description }}</el-descriptions-item>
        <el-descriptions-item label="数据源名称">{{ detailData.dsName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="数据源ID">{{ detailData.dsId || '-' }}</el-descriptions-item>
<!--        <el-descriptions-item label="创建时间">{{ detailData.createTime }}</el-descriptions-item>-->
<!--        <el-descriptions-item label="更新者">{{ detailData.updateBy }}</el-descriptions-item>-->
        <el-descriptions-item label="更新时间">{{ detailData.updateTime }}</el-descriptions-item>
        <el-descriptions-item label="技能内容" :span="2">
          <div class="skill-content-box">{{ detailData.skillContent || '暂无内容' }}</div>
        </el-descriptions-item>
      </el-descriptions>
      <div slot="footer" class="dialog-footer">
        <el-button @click="detailOpen = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { skillPage, skillDetail, skillUpdate, skillDelete, dataSourceList } from "./api";

export default {
  name: "MetadataSkill",
  data() {
    return {
      showSearch: true,
      loading: false,
      list: [],
      total: 0,
      selectedIds: [],

      queryParams: {
        pageNum: 1,
        pageSize: 10,
        skillCode: "",
        skillName: "",
        dsId: ""
      },

      // 数据源下拉选项
      dsOptions: [],

      // 编辑弹窗
      editOpen: false,
      submitting: false,
      editForm: {
        id: null,
        skillCode: "",
        skillName: "",
        skillContent: ""
      },
      editRules: {
        skillName: [
          { required: true, message: "请输入技能名称", trigger: "blur" },
          { max: 200, message: "长度不能超过200个字符", trigger: "blur" }
        ]
      },

      // 详情弹窗
      detailOpen: false,
      detailData: null
    };
  },
  created() {
    this.getList();
    this.getDsOptions();
  },
  methods: {
    async getDsOptions() {
      try {
        const res = await dataSourceList();
        if (res && res.code === 200) {
          this.dsOptions = res.data || [];
        }
      } catch (e) {
        console.error("加载数据源列表失败", e);
      }
    },

    async getList() {
      try {
        this.loading = true;
        const res = await skillPage(this.queryParams);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.list = data.records || [];
          this.total = Number(data.total || 0);
        }
      } catch (e) {
        console.error("查询技能列表失败", e);
      } finally {
        this.loading = false;
      }
    },

    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },

    resetQuery() {
      this.queryParams.skillCode = "";
      this.queryParams.skillName = "";
      this.queryParams.dsId = "";
      this.queryParams.pageNum = 1;
      if (this.$refs.queryForm) {
        this.$refs.queryForm.clearValidate();
      }
      this.getList();
    },

    handleSelectionChange(selection) {
      this.selectedIds = selection.map(item => item.id);
    },

    // 详情
    async handleDetail(row) {
      try {
        const res = await skillDetail({ id: row.id });
        if (res && res.code === 200) {
          this.detailData = res.data;
          this.detailOpen = true;
        }
      } catch (e) {
        console.error("查询技能详情失败", e);
      }
    },

    // 编辑
    handleEdit(row) {
      this.editForm = {
        id: row.id,
        skillCode: row.skillCode,
        skillName: row.skillName,
        skillContent: row.skillContent || ""
      };
      this.editOpen = true;
    },

    handleEditClose() {
      this.submitting = false;
      if (this.$refs.editForm) {
        this.$refs.editForm.clearValidate();
      }
    },

    handleEditSubmit() {
      this.$refs.editForm.validate(async valid => {
        if (!valid) return;
        try {
          this.submitting = true;
          const res = await skillUpdate({
            id: this.editForm.id,
            skillName: this.editForm.skillName,
            skillContent: this.editForm.skillContent
          });
          if (res && res.code === 200) {
            this.$message.success("更新成功");
            this.editOpen = false;
            this.getList();
          }
        } catch (e) {
          console.error("更新技能失败", e);
        } finally {
          this.submitting = false;
        }
      });
    },

    // 单条删除
    handleDelete(row) {
      this.$confirm(`确认删除技能「${row.skillName}」吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await skillDelete({ idList: [row.id] });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.getList();
        }
      }).catch(() => {});
    },

    // 批量删除
    handleBatchDelete() {
      if (this.selectedIds.length === 0) return;
      this.$confirm(`确认删除选中的 ${this.selectedIds.length} 条技能吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await skillDelete({ idList: this.selectedIds });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.selectedIds = [];
          this.getList();
        }
      }).catch(() => {});
    }
  }
};
</script>

<style scoped>
.box-card {
  border: 0;
}
.skill-content-box {
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 300px;
  overflow-y: auto;
  font-family: monospace;
  font-size: 13px;
  line-height: 1.6;
  background: #f5f7fa;
  padding: 8px;
  border-radius: 4px;
}
</style>
