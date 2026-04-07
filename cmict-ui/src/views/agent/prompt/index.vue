<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-card class="box-card" style="margin-bottom: 12px;">
      <el-form ref="queryForm" :model="queryParams" size="small" :inline="true" v-show="showSearch">
        <el-form-item label="提示词编码" prop="promptCode">
          <el-input
            v-model="queryParams.promptCode"
            placeholder="请输入提示词编码"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="提示词名称" prop="promptName">
          <el-input
            v-model="queryParams.promptName"
            placeholder="请输入提示词名称"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd">新增</el-button>
        </el-col>
        <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" style="float: right; margin-bottom: 8px;" />
      </el-row>
    </el-card>

    <!-- 表格区域 -->
    <el-card class="box-card">
      <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="提示词编码" prop="promptCode" width="200" :show-overflow-tooltip="true" />
        <el-table-column label="提示词名称" prop="promptName" :show-overflow-tooltip="true" />
        <el-table-column label="提示词内容" prop="promptContent" :show-overflow-tooltip="true" />
        <el-table-column label="创建者" prop="createBy" width="120" />
        <el-table-column label="创建时间" prop="createTime" width="160" />
        <el-table-column label="更新时间" prop="updateTime" width="160" />
        <el-table-column label="操作" align="center" width="160" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button size="mini" type="text" icon="el-icon-delete" style="color: #f56c6c;" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 批量删除 -->
      <div style="margin-top: 10px;">
        <el-button
          type="danger"
          icon="el-icon-delete"
          size="mini"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
        >批量删除</el-button>
      </div>

      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogOpen" width="680px" append-to-body @close="handleDialogClose">
      <el-form ref="promptForm" :model="form" :rules="rules" label-width="100px" size="small">
        <el-form-item label="提示词编码" prop="promptCode">
          <el-input
            v-model="form.promptCode"
            placeholder="请输入提示词编码，建议使用下划线命名"
            :disabled="dialogMode === 'edit'"
            clearable
          />
        </el-form-item>
        <el-form-item label="提示词名称" prop="promptName">
          <el-input v-model="form.promptName" placeholder="请输入提示词名称" clearable />
        </el-form-item>
        <el-form-item label="提示词内容" prop="promptContent">
          <el-input
            v-model="form.promptContent"
            type="textarea"
            :rows="10"
            placeholder="请输入提示词内容"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { promptPage, promptAdd, promptUpdate, promptDelete } from "./api";

export default {
  name: "AgentPrompt",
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
        promptCode: "",
        promptName: ""
      },

      // 弹窗
      dialogOpen: false,
      dialogTitle: "",
      dialogMode: "add", // add | edit
      submitting: false,
      form: {
        id: null,
        promptCode: "",
        promptName: "",
        promptContent: ""
      },

      rules: {
        promptCode: [
          { required: true, message: "请输入提示词编码", trigger: "blur" },
          { max: 100, message: "长度不能超过100个字符", trigger: "blur" }
        ],
        promptName: [
          { required: true, message: "请输入提示词名称", trigger: "blur" },
          { max: 200, message: "长度不能超过200个字符", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    async getList() {
      try {
        this.loading = true;
        const res = await promptPage(this.queryParams);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.list = data.records || [];
          this.total = Number(data.total || 0);
        }
      } catch (e) {
        console.error("查询提示词列表失败", e);
      } finally {
        this.loading = false;
      }
    },

    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },

    resetQuery() {
      this.queryParams.promptCode = "";
      this.queryParams.promptName = "";
      this.queryParams.pageNum = 1;
      if (this.$refs.queryForm) {
        this.$refs.queryForm.clearValidate();
      }
      this.getList();
    },

    handleSelectionChange(selection) {
      this.selectedIds = selection.map(item => item.id);
    },

    handleAdd() {
      this.dialogMode = "add";
      this.dialogTitle = "新增提示词";
      this.form = { id: null, promptCode: "", promptName: "", promptContent: "" };
      this.dialogOpen = true;
    },

    handleEdit(row) {
      this.dialogMode = "edit";
      this.dialogTitle = "编辑提示词";
      this.form = {
        id: row.id,
        promptCode: row.promptCode,
        promptName: row.promptName,
        promptContent: row.promptContent || ""
      };
      this.dialogOpen = true;
    },

    handleDialogClose() {
      this.submitting = false;
      if (this.$refs.promptForm) {
        this.$refs.promptForm.clearValidate();
      }
    },

    handleSubmit() {
      this.$refs.promptForm.validate(async valid => {
        if (!valid) return;
        try {
          this.submitting = true;
          const api = this.dialogMode === "add" ? promptAdd : promptUpdate;
          const res = await api(this.form);
          if (res && res.code === 200) {
            this.$message.success(this.dialogMode === "add" ? "新增成功" : "更新成功");
            this.dialogOpen = false;
            this.getList();
          }
        } catch (e) {
          console.error("提交提示词失败", e);
        } finally {
          this.submitting = false;
        }
      });
    },

    handleDelete(row) {
      this.$confirm(`确认删除提示词「${row.promptName}」吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await promptDelete({ idList: [row.id] });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.getList();
        }
      }).catch(() => {});
    },

    handleBatchDelete() {
      if (this.selectedIds.length === 0) return;
      this.$confirm(`确认删除选中的 ${this.selectedIds.length} 条提示词吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await promptDelete({ idList: this.selectedIds });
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
</style>
