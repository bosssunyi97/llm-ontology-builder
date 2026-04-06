<!-- 人工录入（Vue2 版） -->
<template>
  <div>
    <template v-if="formData.metricType === 'SINGLE_LEVEL'">
      <el-form-item label="录入指标值" prop="inputValue">
        <el-input
          v-model.trim="formData.inputValue"
          placeholder="请输入录入指标值"
          maxlength="100"
          clearable
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="请求类型" prop="requestMethod">
        <el-select v-model="formData.requestMethod" placeholder="请选择请求类型" clearable style="width: 100%">
          <el-option label="get" value="get" />
          <el-option label="post" value="post" />
        </el-select>
      </el-form-item>

      <el-form-item label="返回类型" prop="resultType">
        <el-select v-model="formData.resultType" placeholder="请选择返回类型" clearable style="width: 100%">
          <el-option
            v-for="item in resultTypeEnum"
            :key="item.value"
            :label="item.key"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model.trim="formData.remark"
          :placeholder="isViewMode ? '无' : '请输入备注'"
          type="textarea"
          maxlength="500"
          clearable
          style="width: 100%"
        />
      </el-form-item>
    </template>

    <template v-else-if="formData.metricType === 'MULTI_LEVEL'">
      <el-form-item label="维度名称" prop="subjectName">
        <el-input
          v-model.trim="formData.subjectName"
          placeholder="请输入维度名称"
          maxlength="100"
          clearable
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="维度编码" prop="subjectCodes">
        <el-input
          v-model.trim="formData.subjectCodes"
          placeholder="请输入维度编码"
          maxlength="100"
          clearable
          style="width: 100%"
        />
      </el-form-item>

      <el-alert
        type="info"
        :closable="false"
        title="多维人工录入的导入/维护能力待后续接入（当前仅做表单占位，保证项目可启动）"
      />
    </template>
  </div>
</template>

<script>
export default {
  name: "IndicatorManualInput",
  props: {
    formData: {
      type: Object,
      required: true
    },
    isViewMode: {
      type: Boolean,
      default: false
    },
    resultTypeEnum: {
      type: Array,
      default: function() {
        return [];
      }
    }
  }
};
</script>
