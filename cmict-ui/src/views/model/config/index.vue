<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-card class="box-card" style="margin-bottom: 12px;">
      <el-form ref="queryForm" :model="queryParams" size="small" :inline="true" v-show="showSearch">
        <el-form-item label="模型名称" prop="modelName">
          <el-input
            v-model="queryParams.modelName"
            placeholder="请输入模型名称"
            clearable
            style="width: 180px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="模型类型" prop="modelType">
          <el-select v-model="queryParams.modelType" placeholder="全部类型" clearable style="width: 140px">
            <el-option v-for="t in modelTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 100px">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd">新增模型</el-button>
        </el-col>
        <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" style="float: right; margin-bottom: 8px;" />
      </el-row>
    </el-card>

    <!-- 表格区域 -->
    <el-card class="box-card">
      <el-table v-loading="loading" :data="list">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="模型名称" prop="modelName" min-width="140" :show-overflow-tooltip="true" />
        <el-table-column label="模型类型" prop="modelType" width="110">
          <template slot-scope="scope">
            <el-tag :type="typeTagMap[scope.row.modelType] || 'info'" size="small">{{ scope.row.modelType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="模型编码" prop="modelCode" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="服务商" prop="provider" width="100" :show-overflow-tooltip="true" />
        <el-table-column label="API地址" prop="baseUrl" min-width="200" :show-overflow-tooltip="true" />
        <el-table-column label="默认" prop="isDefault" width="70" align="center">
          <template slot-scope="scope">
            <el-tag v-if="scope.row.isDefault === 1" type="success" size="small">默认</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" prop="status" width="80" align="center">
          <template slot-scope="scope">
            <el-switch
              v-model="scope.row.status"
              :active-value="1"
              :inactive-value="0"
              @change="handleStatusChange(scope.row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="155" />
        <el-table-column label="操作" align="center" width="160" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button size="mini" type="text" icon="el-icon-delete" style="color: #f56c6c;" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.currentPage"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogOpen" width="640px" append-to-body @close="handleDialogClose">
      <el-form ref="modelForm" :model="form" :rules="rules" label-width="100px" size="small">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="模型名称" prop="modelName">
              <el-input v-model="form.modelName" placeholder="如：DeepSeek-Chat" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型类型" prop="modelType">
              <el-select v-model="form.modelType" placeholder="请选择" style="width:100%">
                <el-option v-for="t in modelTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="模型编码" prop="modelCode">
              <el-input v-model="form.modelCode" placeholder="如：deepseek-chat" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务商" prop="provider">
              <el-select v-model="form.provider" placeholder="请选择" clearable style="width:100%" allow-create filterable>
                <el-option label="openai" value="openai" />
                <el-option label="azure" value="azure" />
                <el-option label="ollama" value="ollama" />
                <el-option label="custom" value="custom" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="API地址" prop="baseUrl">
          <el-input v-model="form.baseUrl" placeholder="如：https://api.deepseek.com" clearable />
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="form.apiKey" placeholder="sk-xxxx（可选，Ollama等不需要）" show-password clearable />
        </el-form-item>
        <el-form-item label="API版本" prop="apiVersion">
          <el-input v-model="form.apiVersion" placeholder="Azure等需填写，如 2024-02-01" clearable />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="最大Token" prop="maxTokens">
              <el-input-number v-model="form.maxTokens" :min="256" :max="128000" :step="1024" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="温度" prop="temperature">
              <el-input-number v-model="form.temperature" :min="0" :max="2" :step="0.1" :precision="1" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="设为默认" prop="isDefault">
              <el-radio-group v-model="form.isDefault">
                <el-radio :label="1">是</el-radio>
                <el-radio :label="0">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio :label="1">启用</el-radio>
                <el-radio :label="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息（可选）" />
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
import { modelConfigPage, modelConfigAdd, modelConfigUpdate, modelConfigDelete } from "./api";

const defaultForm = () => ({
  id: null,
  modelName: "",
  modelType: "LLM",
  modelCode: "",
  provider: "openai",
  baseUrl: "",
  apiKey: "",
  apiVersion: "",
  maxTokens: 8192,
  temperature: 0.7,
  isDefault: 0,
  status: 1,
  remark: ""
});

export default {
  name: "ModelConfig",
  data() {
    return {
      showSearch: true,
      loading: false,
      list: [],
      total: 0,

      modelTypeOptions: [
        { value: "LLM", label: "大语言模型 LLM" },
        { value: "EMBEDDING", label: "向量模型 Embedding" },
        { value: "RERANK", label: "重排序模型 Rerank" },
        { value: "TTS", label: "语音合成 TTS" },
        { value: "STT", label: "语音识别 STT" }
      ],
      typeTagMap: {
        LLM: "primary",
        EMBEDDING: "success",
        RERANK: "warning",
        TTS: "",
        STT: "info"
      },

      queryParams: {
        currentPage: 1,
        pageSize: 10,
        modelName: "",
        modelType: "",
        status: ""
      },

      dialogOpen: false,
      dialogTitle: "",
      dialogMode: "add",
      submitting: false,
      form: defaultForm(),

      rules: {
        modelName: [{ required: true, message: "请输入模型名称", trigger: "blur" }],
        modelType: [{ required: true, message: "请选择模型类型", trigger: "change" }],
        modelCode: [{ required: true, message: "请输入模型编码", trigger: "blur" }],
        baseUrl: [{ required: true, message: "请输入API地址", trigger: "blur" }],
        isDefault: [{ required: true, message: "请选择是否默认", trigger: "change" }],
        status: [{ required: true, message: "请选择状态", trigger: "change" }]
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
        const res = await modelConfigPage(this.queryParams);
        if (res && res.code === 200) {
          const data = res.data || {};
          this.list = data.records || [];
          this.total = Number(data.total || 0);
        }
      } catch (e) {
        console.error("查询模型列表失败", e);
      } finally {
        this.loading = false;
      }
    },

    handleQuery() {
      this.queryParams.currentPage = 1;
      this.getList();
    },

    resetQuery() {
      this.queryParams = { currentPage: 1, pageSize: 10, modelName: "", modelType: "", status: "" };
      this.getList();
    },

    handleAdd() {
      this.dialogMode = "add";
      this.dialogTitle = "新增模型";
      this.form = defaultForm();
      this.dialogOpen = true;
    },

    handleEdit(row) {
      this.dialogMode = "edit";
      this.dialogTitle = "编辑模型";
      this.form = {
        id: row.id,
        modelName: row.modelName,
        modelType: row.modelType,
        modelCode: row.modelCode,
        provider: row.provider,
        baseUrl: row.baseUrl,
        apiKey: row.apiKey,
        apiVersion: row.apiVersion,
        maxTokens: row.maxTokens,
        temperature: Number(row.temperature),
        isDefault: row.isDefault,
        status: row.status,
        remark: row.remark
      };
      this.dialogOpen = true;
    },

    handleDialogClose() {
      this.submitting = false;
      if (this.$refs.modelForm) {
        this.$refs.modelForm.clearValidate();
      }
    },

    handleSubmit() {
      this.$refs.modelForm.validate(async valid => {
        if (!valid) return;
        try {
          this.submitting = true;
          const api = this.dialogMode === "add" ? modelConfigAdd : modelConfigUpdate;
          const res = await api(this.form);
          if (res && res.code === 200) {
            this.$message.success(this.dialogMode === "add" ? "新增成功" : "更新成功");
            this.dialogOpen = false;
            this.getList();
          }
        } catch (e) {
          console.error("提交失败", e);
        } finally {
          this.submitting = false;
        }
      });
    },

    async handleStatusChange(row) {
      try {
        const res = await modelConfigUpdate({
          id: row.id,
          modelName: row.modelName,
          modelType: row.modelType,
          modelCode: row.modelCode,
          baseUrl: row.baseUrl,
          isDefault: row.isDefault,
          status: row.status
        });
        if (res && res.code === 200) {
          this.$message.success(`已${row.status === 1 ? "启用" : "禁用"}模型`);
        } else {
          row.status = row.status === 1 ? 0 : 1;
        }
      } catch (e) {
        row.status = row.status === 1 ? 0 : 1;
      }
    },

    handleDelete(row) {
      this.$confirm(`确认删除模型「${row.modelName}」吗？`, "提示", {
        type: "warning"
      }).then(async () => {
        const res = await modelConfigDelete({ id: row.id });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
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
