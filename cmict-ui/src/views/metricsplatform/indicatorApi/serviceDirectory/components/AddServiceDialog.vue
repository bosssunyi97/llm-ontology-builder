<!-- 新增/编辑服务弹窗（Vue2 版，暂未对外开放入口） -->
<template>
  <el-dialog
    :title="title || '新增服务'"
    :visible.sync="dialogVisible"
    width="900px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
  >
    <el-form ref="formRef" :model="formData" label-width="130px" :rules="rules">
      <el-form-item label="所属目录：" prop="catalogId" required>
        <el-select
          v-model="formData.catalogId"
          placeholder="请选择所属目录"
          style="width:100%"
        >
          <el-option
            v-for="item in flatDirectoryOptions"
            :key="item.id"
            :label="item.label"
            :value="item.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="服务名称：" prop="apiName" required>
        <el-input v-model.trim="formData.apiName" placeholder="请输入服务名称" />
      </el-form-item>

      <el-form-item label="服务编码：" prop="apiCode" required>
        <el-input v-model.trim="formData.apiCode" placeholder="请输入服务编码" />
      </el-form-item>

      <el-form-item label="数据源：" prop="dsId" required>
        <el-select v-model="formData.dsId" placeholder="请选择" style="width:100%">
          <el-option
            v-for="item in dataSourceOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="SQL语句：" prop="executedSql" required>
        <el-input v-model.trim="formData.executedSql" type="textarea" :rows="6" placeholder="输入SQL语句" />
      </el-form-item>

      <el-form-item label="输入参数：">
        <div v-if="formData.params.length" class="params-wrapper">
          <div class="params-scroll">
            <div v-for="(param, index) in formData.params" :key="index" class="param-column">
              <div class="param-header">
                <span class="param-title">参数名称：{{ param.paramName || "未命名参数" }}</span>
                <el-button type="danger" icon="el-icon-delete" circle size="mini" @click="removeParam(index)" />
              </div>
              <div class="param-item"><div class="param-label">参数名称：</div><el-input v-model="param.paramName" placeholder="请输入参数名称" /></div>
              <div class="param-item"><div class="param-label">参数编码：</div><el-input v-model="param.paramField" placeholder="请输入参数编码" /></div>
              <div class="param-item">
                <div class="param-label">参数表达式：</div>
                <el-input :value="param.paramField ? '#{param.' + param.paramField + '}' : ''" disabled />
              </div>
              <div class="param-item">
                <div class="param-label">数据类型：</div>
                <el-select v-model="param.fieldType" placeholder="请选择" style="width:100%">
                  <el-option v-for="item in fieldTypeOptions" :key="item.key" :label="item.value" :value="item.key" />
                </el-select>
              </div>
              <div class="param-item"><div class="param-label">数据校验：</div><el-input v-model="param.regularExpression" placeholder="请输入正则表达式" /></div>
              <div class="param-item">
                <div class="param-label">是否空白检查：</div>
                <el-select v-model="param.required" placeholder="请选择" style="width:100%">
                  <el-option label="是" :value="1" />
                  <el-option label="否" :value="0" />
                </el-select>
              </div>
              <div class="param-item"><div class="param-label">说明：</div><el-input v-model="param.remark" type="textarea" :rows="3" placeholder="请输入说明" /></div>
            </div>
          </div>
        </div>
        <div class="add-param-button">
          <el-button type="primary" @click="addParam">添加参数</el-button>
        </div>
      </el-form-item>

      <el-form-item label="记录数限制：">
        <div class="record-limit">
          <el-radio-group v-model="formData.limitType">
            <el-radio :label="0">无限制</el-radio>
            <el-radio :label="1">有限制</el-radio>
          </el-radio-group>
          <el-input-number
            v-if="formData.limitType === 1"
            v-model="formData.recordNum"
            :min="1"
            :max="1000"
            class="limit-input"
          />
        </div>
      </el-form-item>

      <el-form-item label="请求方式：" prop="requestMethod" required>
        <el-select v-model="formData.requestMethod" placeholder="请选择请求方式" style="width:100%">
          <el-option label="GET" value="GET" />
          <el-option label="POST" value="POST" />
        </el-select>
      </el-form-item>

      <el-form-item label="返回结果类型：" prop="resultType" required>
        <el-select v-model="formData.resultType" placeholder="请选择" style="width:100%">
          <el-option v-for="item in resultTypeOptions" :key="item.key" :label="item.value" :value="item.key" />
        </el-select>
      </el-form-item>

      <el-form-item v-if="formData.resultType === 'Page'" label="计数SQL：" prop="countSql" required>
        <el-input v-model.trim="formData.countSql" type="textarea" :rows="4" placeholder="请输入自定义 SQL" />
      </el-form-item>

      <el-form-item label="备注：">
        <el-input v-model.trim="formData.remark" type="textarea" :rows="4" placeholder="请输入结果说明" />
      </el-form-item>
    </el-form>

    <div slot="footer">
      <el-button @click="handleCancel">取消</el-button>
      <el-button type="primary" @click="handleSaveOrPublish(1)">保存服务接口</el-button>
      <el-button type="primary" @click="handleSaveOrPublish(0)">立即发布服务接口</el-button>
    </div>
  </el-dialog>
</template>

<script>
import {
  getParamFieldTypeListApi,
  getResultFieldTypeListApi,
  addServiceApi,
  updateServiceApi,
  getDataSourceListApi
} from "../api";

function flattenTree(list, result = []) {
  (list || []).forEach(node => {
    result.push(node);
    if (node.children) flattenTree(node.children, result);
  });
  return result;
}

export default {
  name: "AddServiceDialog",
  props: {
    visible: { type: Boolean, default: false },
    title: { type: String, default: "新增服务" },
    directoryOptions: { type: Array, default: () => [] },
    initialData: { type: Object, default: null },
    isEdit: { type: Boolean, default: false },
    currentNode: { type: Object, default: null }
  },
  data() {
    return {
      formData: {
        catalogId: "",
        apiName: "",
        apiCode: "",
        dsId: "",
        executedSql: "",
        params: [],
        recordNum: 0,
        limitType: 0,
        resultType: "",
        requestMethod: "",
        remark: "",
        countSql: ""
      },
      rules: {
        catalogId: [{ required: true, message: "请选择所属目录", trigger: "change" }],
        apiName: [{ required: true, message: "请输入服务名称", trigger: "blur" }],
        apiCode: [{ required: true, message: "请输入服务编码", trigger: "blur" }],
        dsId: [{ required: true, message: "请选择数据源", trigger: "change" }],
        executedSql: [{ required: true, message: "请输入SQL语句", trigger: "blur" }],
        requestMethod: [{ required: true, message: "请选择请求方式", trigger: "change" }],
        resultType: [{ required: true, message: "请选择返回结果类型", trigger: "change" }]
      },
      fieldTypeOptions: [],
      resultTypeOptions: [],
      dataSourceOptions: []
    };
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    },
    flatDirectoryOptions() {
      return flattenTree(this.directoryOptions);
    }
  },
  watch: {
    initialData(newVal) {
      if (newVal) {
        Object.assign(this.formData, JSON.parse(JSON.stringify(newVal)));
      } else {
        this.resetForm();
        if (this.currentNode && !this.isEdit) {
          this.formData.catalogId = this.currentNode.id;
        }
      }
    }
  },
  created() {
    this.getFieldTypeList();
    this.getResultTypeList();
    this.getDataSourceList();
  },
  methods: {
    async getFieldTypeList() {
      try {
        const res = await getParamFieldTypeListApi();
        if (res && res.code === 200) this.fieldTypeOptions = res.data || [];
      } catch (e) { console.error(e); }
    },
    async getResultTypeList() {
      try {
        const res = await getResultFieldTypeListApi();
        if (res && res.code === 200) this.resultTypeOptions = res.data || [];
      } catch (e) { console.error(e); }
    },
    async getDataSourceList() {
      try {
        const res = await getDataSourceListApi();
        if (res && res.code === 200) {
          this.dataSourceOptions = (res.data || []).map(item => ({ value: item.id, label: item.dsName }));
        }
      } catch (e) { console.error(e); }
    },
    addParam() {
      this.formData.params.push({ paramName: "", paramField: "", fieldType: "", regularExpression: "", required: 0, remark: "" });
    },
    removeParam(index) {
      this.formData.params.splice(index, 1);
    },
    resetForm() {
      Object.assign(this.formData, { catalogId: "", apiName: "", apiCode: "", dsId: "", executedSql: "", params: [], recordNum: 0, limitType: 0, resultType: "", requestMethod: "", remark: "", countSql: "" });
      this.$nextTick(() => { if (this.$refs.formRef) this.$refs.formRef.clearValidate(); });
    },
    handleCancel() {
      this.resetForm();
      this.dialogVisible = false;
    },
    async handleSaveOrPublish(disabled) {
      try {
        await this.$refs.formRef.validate();
        const dsObj = this.dataSourceOptions.find(d => d.value === this.formData.dsId);
        const params = {
          ...this.formData,
          dsName: dsObj ? dsObj.label : "",
          recordNum: this.formData.limitType === 0 ? 0 : this.formData.recordNum,
          disabled
        };
        const api = this.isEdit ? updateServiceApi : addServiceApi;
        const res = await api(params);
        if (res && res.code === 200) {
          this.$message.success(this.isEdit ? "更新成功" : "保存成功");
          this.$emit("refresh", this.formData);
          this.resetForm();
          this.dialogVisible = false;
        }
      } catch (e) {
        console.error("表单验证或提交失败", e);
      }
    }
  }
};
</script>

<style scoped>
.params-wrapper { width: 100%; margin-bottom: 15px; }
.params-scroll { width: 100%; display: flex; gap: 20px; overflow-x: auto; padding-bottom: 10px; }
.param-column { flex: none; width: 400px; border: 1px solid #ebeef5; border-radius: 4px; padding: 15px; }
.param-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 15px; padding-bottom: 10px; border-bottom: 1px dashed #ebeef5; }
.param-title { font-weight: bold; color: #409eff; }
.param-item { display: flex; align-items: flex-start; margin-bottom: 15px; }
.param-label { width: 100px; text-align: right; padding-right: 12px; color: #606266; line-height: 32px; white-space: nowrap; }
.add-param-button { text-align: center; margin-top: 10px; }
.record-limit { display: flex; align-items: center; }
.limit-input { margin-left: 20px; width: 120px; }
</style>
