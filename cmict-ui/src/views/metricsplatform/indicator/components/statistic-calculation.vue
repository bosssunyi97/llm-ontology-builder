<!-- 统计计算（SQL 挂接）（Vue2 版） -->
<template>
  <div>
    <el-form-item label="数据源" prop="dsId">
      <el-select v-model="formData.dsId" placeholder="请选择数据源" style="width: 100%" clearable>
        <el-option
          v-for="item in dataSourceOptions"
          :key="item.id"
          :value="item.id"
          :label="item.dsName"
        />
      </el-select>
    </el-form-item>

    <el-form-item label="SQL语句" prop="executedSql">
      <el-input v-model="formData.executedSql" type="textarea" :rows="6" placeholder="请输入SQL语句" />
    </el-form-item>

    <el-form-item label="输入参数">
      <div v-if="formData.params && formData.params.length > 0" class="params-wrapper">
        <div class="params-container">
          <div class="params-scroll">
            <div v-for="(param, index) in formData.params" :key="index" class="param-column">
              <div class="param-header">
                <span class="param-title">参数名称：{{ param.paramName || '未命名参数' }}</span>
                <el-button
                  type="danger"
                  icon="el-icon-delete"
                  circle
                  size="mini"
                  @click="removeParam(index)"
                />
              </div>

              <div class="param-item">
                <div class="param-label">参数名称：</div>
                <el-input v-model="param.paramName" placeholder="请输入参数名称" />
              </div>

              <div class="param-item">
                <div class="param-label">参数编码：</div>
                <el-input v-model="param.paramField" placeholder="请输入参数编码" />
              </div>

              <div class="param-item">
                <div class="param-label">参数表达式：</div>
                <el-input
                  :value="param.paramField ? '#{param.' + param.paramField + '}' : ''"
                  placeholder="参数表达式"
                  :disabled="true"
                />
              </div>

              <div class="param-item">
                <div class="param-label">数据类型：</div>
                <el-select v-model="param.fieldType" placeholder="请选择" style="width: 100%" clearable>
                  <el-option
                    v-for="item in fieldTypeOptions"
                    :key="item.key"
                    :label="item.value"
                    :value="item.key"
                  />
                </el-select>
              </div>

              <div class="param-item">
                <div class="param-label">数据校验：</div>
                <el-input v-model="param.regularExpression" placeholder="请输入正则表达式" />
              </div>

              <div class="param-item">
                <div class="param-label">是否空白检查：</div>
                <el-select v-model="param.required" placeholder="请选择" style="width: 100%" clearable>
                  <el-option label="是" :value="1" />
                  <el-option label="否" :value="0" />
                </el-select>
              </div>

              <div class="param-item">
                <div class="param-label">说明：</div>
                <el-input v-model="param.remark" type="textarea" :rows="3" placeholder="请输入说明" />
              </div>
            </div>
          </div>
        </div>
      </div>
      <el-button type="primary" size="mini" @click="addParam">添加参数</el-button>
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

    <el-form-item v-if="formData.resultType === 'Page'" label="计数SQL" prop="countSql">
      <el-input v-model="formData.countSql" type="textarea" :rows="6" placeholder="请输入计数SQL" />
    </el-form-item>
  </div>
</template>

<script>
import { dataSourceList, paramFieldTypeList } from "../api";

export default {
  name: "IndicatorStatisticCalculation",
  props: {
    formData: {
      type: Object,
      required: true
    },
    resultTypeEnum: {
      type: Array,
      default: function() {
        return [];
      }
    }
  },
  data() {
    return {
      dataSourceOptions: [],
      fieldTypeOptions: []
    };
  },
  created() {
    this.getDataSourceList();
    this.getFieldTypeList();
  },
  methods: {
    addParam() {
      if (!this.formData.params) {
        this.$set(this.formData, "params", []);
      }
      this.formData.params.push({
        paramName: "",
        paramField: "",
        fieldType: "",
        regularExpression: "",
        required: 0,
        remark: ""
      });
    },
    removeParam(index) {
      if (!this.formData.params) return;
      this.formData.params.splice(index, 1);
    },
    async getDataSourceList() {
      try {
        const res = await dataSourceList();
        if (res && res.code === 200) {
          this.dataSourceOptions = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取数据源列表失败", e);
      }
    },
    async getFieldTypeList() {
      try {
        const res = await paramFieldTypeList();
        if (res && res.code === 200) {
          this.fieldTypeOptions = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取参数类型列表失败", e);
      }
    }
  }
};
</script>

<style scoped lang="scss">
.params-wrapper {
  width: 100%;
  margin-bottom: 15px;
}

.params-container {
  width: 100%;
  overflow: hidden;
}

.params-scroll {
  width: 100%;
  height: 100%;
  overflow-x: auto;
  overflow-y: hidden;
  white-space: nowrap;
  display: flex;
  gap: 20px;
  padding-bottom: 20px;
}

.param-column {
  flex: none;
  width: 400px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 15px;
  display: inline-block;
  vertical-align: top;
}

.param-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px dashed #ebeef5;
}

.param-title {
  font-weight: bold;
  color: #409eff;
}

.param-item {
  display: flex;
  align-items: flex-start;
  margin-bottom: 15px;
}

.param-label {
  width: 140px;
  text-align: right;
  padding-right: 12px;
  color: #606266;
  line-height: 32px;
  white-space: nowrap;
}
</style>
