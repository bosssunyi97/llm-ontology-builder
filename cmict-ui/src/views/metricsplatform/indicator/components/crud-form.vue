<!-- 指标定义创建/编辑/详情 表单（Vue2 版） -->
<template>
  <el-form
    ref="formRef"
    :model="submitForm"
    :rules="rules"
    :disabled="isViewMode"
    label-suffix=":"
    label-position="right"
    label-width="120px"
  >
    <el-form-item label="所属主题" prop="catalogId">
      <treeselect
        v-model="submitForm.catalogId"
        :options="catalogOptions"
        :normalizer="catalogNormalizer"
        placeholder="请选择所属主题"
        :disabled="isViewMode"
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标名称" prop="metricName">
      <el-input
        v-model.trim="submitForm.metricName"
        placeholder="请输入指标名称"
        maxlength="100"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标编码" prop="metricCode">
      <el-input
        v-model.trim="submitForm.metricCode"
        placeholder="请输入指标编码"
        maxlength="100"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标定义" prop="metricDefinition">
      <el-input
        v-model.trim="submitForm.metricDefinition"
        type="textarea"
        :placeholder="isViewMode ? '无' : '请输入指标定义'"
        maxlength="500"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标单位" prop="metricUnit">
      <el-input
        v-model.trim="submitForm.metricUnit"
        placeholder="请输入指标单位"
        maxlength="100"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标数据来源" prop="dataSource">
      <el-select
        v-model="submitForm.dataSource"
        placeholder="请选择指标数据来源"
        clearable
        style="width: 100%"
      >
        <el-option
          v-for="item in dataSourceEnum"
          :key="item.code"
          :label="item.name"
          :value="item.code"
        />
      </el-select>
    </el-form-item>

    <el-form-item label="指标类型" prop="metricType">
      <el-select
        v-model="submitForm.metricType"
        placeholder="请选择指标类型"
        clearable
        style="width: 100%"
      >
        <el-option
          v-for="item in metricTypeEnum"
          :key="item.code"
          :label="item.name"
          :value="item.code"
          :disabled="submitForm.dataSource === 'MANUAL_INPUT' && item.code === 'MULTI_LEVEL'"
        />
      </el-select>
    </el-form-item>

    <template v-if="mode === 'view'">
      <el-form-item label="创建人" prop="creator">
        {{ submitForm.creator ? submitForm.creator : "" }}
      </el-form-item>
      <el-form-item label="创建时间" prop="createTime">
        {{ submitForm.createTime ? submitForm.createTime : "" }}
      </el-form-item>
    </template>
  </el-form>
</template>

<script>
import Treeselect from "@riophae/vue-treeselect";
import "@riophae/vue-treeselect/dist/vue-treeselect.css";

export default {
  name: "IndicatorCrudForm",
  components: { Treeselect },
  props: {
    mode: {
      type: String,
      default: "add" // add | update | view
    },
    metricTypeEnum: {
      type: Array,
      default: function() {
        return [];
      }
    },
    dataSourceEnum: {
      type: Array,
      default: function() {
        return [];
      }
    },
    catalogOptions: {
      type: Array,
      default: function() {
        return [];
      }
    }
  },
  data() {
    return {
      submitForm: this.initForm(),
      rules: {
        catalogId: [{ required: true, message: "请选择所属主题", trigger: "change" }],
        metricName: [{ required: true, message: "请输入指标名称", trigger: "blur" }],
        metricCode: [{ required: true, message: "请输入指标编码", trigger: "blur" }],
        metricUnit: [{ required: true, message: "请输入指标单位", trigger: "blur" }],
        dataSource: [{ required: true, message: "请选择指标数据源", trigger: "change" }],
        metricType: [{ required: true, message: "请选择指标类型", trigger: "change" }]
      }
    };
  },
  computed: {
    isViewMode() {
      return this.mode === "view";
    }
  },
  watch: {
    "submitForm.dataSource": function(newVal) {
      if (newVal === "MANUAL_INPUT" && this.submitForm.metricType === "MULTI_LEVEL") {
        this.submitForm.metricType = "";
      }
    }
  },
  methods: {
    initForm() {
      return {
        id: "",
        catalogId: null,
        metricName: "",
        metricCode: "",
        metricDefinition: "",
        metricUnit: "",
        dataSource: "",
        metricType: "",
        createTime: "",
        creator: ""
      };
    },
    reset() {
      this.submitForm = this.initForm();
      this.$nextTick(() => {
        if (this.$refs.formRef) {
          this.$refs.formRef.clearValidate();
        }
      });
    },
    initData(data) {
      // 保持响应式引用（只做字段覆盖）
      const merged = Object.assign(this.initForm(), data || {});
      Object.keys(merged).forEach(k => {
        this.$set(this.submitForm, k, merged[k]);
      });
    },
    validate(cb) {
      if (!this.$refs.formRef) return cb && cb(false);
      this.$refs.formRef.validate(cb);
    },
    catalogNormalizer(node) {
      return {
        id: node.id,
        label: node.catalogName,
        children: node.children
      };
    }
  }
};
</script>
