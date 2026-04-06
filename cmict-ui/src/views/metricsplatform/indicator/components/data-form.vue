<!-- 数据挂接表单（Vue2 版） -->
<template>
  <el-form
    ref="formRef"
    :model="submitForm"
    :rules="rules"
    :disabled="isViewMode"
    label-suffix=":"
    label-position="right"
    label-width="140px"
  >
    <el-form-item label="所属主题" prop="catalogId">
      <treeselect
        v-model="submitForm.catalogId"
        :options="catalogOptions"
        :normalizer="catalogNormalizer"
        placeholder="请选择所属主题"
        :disabled="true"
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="指标名称" prop="metricName">
      <el-input v-model.trim="submitForm.metricName" placeholder="无" maxlength="100" clearable disabled style="width: 100%" />
    </el-form-item>

    <el-form-item label="指标编码" prop="metricCode">
      <el-input v-model.trim="submitForm.metricCode" placeholder="无" maxlength="100" clearable disabled style="width: 100%" />
    </el-form-item>

    <el-form-item label="指标定义" prop="metricDefinition">
      <el-input v-model.trim="submitForm.metricDefinition" type="textarea" placeholder="无" maxlength="500" clearable disabled style="width: 100%" />
    </el-form-item>

    <el-form-item label="指标单位" prop="metricUnit">
      <el-input v-model.trim="submitForm.metricUnit" placeholder="无" maxlength="100" clearable disabled style="width: 100%" />
    </el-form-item>

    <el-form-item label="指标数据来源" prop="dataSource">
      <el-select v-model="submitForm.dataSource" placeholder="无" clearable disabled style="width: 100%">
        <el-option v-for="item in dataSourceEnum" :key="item.code" :label="item.name" :value="item.code" />
      </el-select>
    </el-form-item>

    <el-form-item label="指标类型" prop="metricType">
      <el-select v-model="submitForm.metricType" placeholder="无" clearable disabled style="width: 100%">
        <el-option v-for="item in metricTypeEnum" :key="item.code" :label="item.name" :value="item.code" />
      </el-select>
    </el-form-item>

    <!-- 人工录入 / 统计计算 -->
    <manual-input
      v-if="(!isViewMode && submitForm.dataSource === 'MANUAL_INPUT') || (isViewMode && submitForm.dataSource === 'MANUAL_INPUT' && submitForm.hookStatus === 'HOOK')"
      :formData="submitForm"
      :isViewMode="isViewMode"
      :resultTypeEnum="resultTypeEnum"
    />

    <statistic-calculation
      v-if="(!isViewMode && submitForm.dataSource === 'STATISTIC_CALCULATION') || (isViewMode && submitForm.dataSource === 'STATISTIC_CALCULATION' && submitForm.hookStatus === 'HOOK')"
      :formData="submitForm"
      :resultTypeEnum="resultTypeEnum"
    />

    <template v-if="isViewMode">
      <el-form-item v-if="submitForm.hookStatus === 'HOOK'" label="服务接口调用地址" prop="dpiURL">
        <el-input v-model.trim="submitForm.dpiURL" placeholder="无" maxlength="500" clearable style="width: 100%">
          <template slot="append">
            <el-button
              type="text"
              icon="el-icon-document-copy"
              @click="handleCopy(submitForm.dpiURL)"
              title="复制"
            />
          </template>
        </el-input>
      </el-form-item>

      <el-form-item v-if="submitForm.hookStatus === 'HOOK'" label="请求示例" prop="userParam">
        <el-input v-model.trim="submitForm.userParam" placeholder="无" type="textarea" maxlength="500" clearable disabled style="width: 100%" />
      </el-form-item>

      <el-form-item label="数据挂接状态" prop="hookStatus">
        {{ submitForm.hookStatus === 'HOOK' ? '已挂接' : '未挂接' }}
      </el-form-item>

      <el-form-item v-if="submitForm.hookStatus === 'HOOK'" label="数据挂接时间" prop="createTime">
        {{ submitForm.createTime || '' }}
      </el-form-item>

      <el-form-item v-if="submitForm.hookStatus === 'HOOK'" label="操作人" prop="creator">
        {{ submitForm.creator || '' }}
      </el-form-item>
    </template>
  </el-form>
</template>

<script>
import Treeselect from "@riophae/vue-treeselect";
import "@riophae/vue-treeselect/dist/vue-treeselect.css";

import ManualInput from "./manual-input.vue";
import StatisticCalculation from "./statistic-calculation.vue";
import { resultTypeEnum } from "../api";

export default {
  name: "IndicatorDataForm",
  components: { Treeselect, ManualInput, StatisticCalculation },
  props: {
    mode: {
      type: String,
      default: "update" // update | view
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
      resultTypeEnum: [],
      submitForm: this.initForm(),
      rules: {
        catalogId: [{ required: true, message: "请选择所属主题", trigger: "change" }],
        metricName: [{ required: true, message: "请输入指标名称", trigger: "blur" }],
        metricCode: [{ required: true, message: "请输入指标编码", trigger: "blur" }],
        metricUnit: [{ required: true, message: "请输入指标单位", trigger: "blur" }],
        dataSource: [{ required: true, message: "请选择指标数据源", trigger: "change" }],
        metricType: [{ required: true, message: "请选择指标类型", trigger: "change" }],
        inputValue: [{ required: true, message: "请输入录入指标值", trigger: "change" }],
        resultType: [{ required: true, message: "请选择结果类型", trigger: "change" }],
        requestMethod: [{ required: true, message: "请选择请求方法", trigger: "change" }],
        dsId: [{ required: true, message: "请选择数据源", trigger: "change" }],
        executedSql: [{ required: true, message: "请输入SQL语句", trigger: "change" }],
        countSql: [{ required: true, message: "请输入计数SQL", trigger: "change" }]
      }
    };
  },
  computed: {
    isViewMode() {
      return this.mode === "view";
    }
  },
  watch: {
    "submitForm.resultType": function(newVal) {
      // 多维 + 分页 + 尚未挂接：默认补两个分页参数
      if (
        newVal === "Page" &&
        this.submitForm.dataSource === "STATISTIC_CALCULATION" &&
        this.submitForm.hookStatus !== "HOOK"
      ) {
        this.$set(this.submitForm, "params", [
          {
            paramName: "当前页",
            paramField: "currentPage",
            fieldType: "Long",
            regularExpression: "",
            required: 0,
            remark: ""
          },
          {
            paramName: "页大小",
            paramField: "pageSize",
            fieldType: "Long",
            regularExpression: "",
            required: 0,
            remark: ""
          }
        ]);
      }
    }
  },
  created() {
    this.getResultTypeEnum();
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

        inputValue: "",
        resultType: "",
        requestMethod: "",
        remark: "",
        subjectName: "",
        subjectCodes: "",
        dsId: "",
        executedSql: "",
        dpiURL: "",
        params: [],
        hookStatus: "",
        recordNum: 0,
        countSql: "",

        creator: "",
        createTime: "",
        userParam: "",
        dataApiDetails: null
      };
    },
    async getResultTypeEnum() {
      try {
        const res = await resultTypeEnum();
        if (res && res.code === 200) {
          this.resultTypeEnum = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取返回类型枚举失败", e);
      }
    },
    initData(data) {
      const base = this.initForm();
      const merged = Object.assign(base, data || {});
      // 兼容后端把详情拆在 dataApiDetails 里，排除 id 防止子表 id 覆盖主表 id
      if (merged.dataApiDetails && typeof merged.dataApiDetails === "object") {
        const { id: _ignored, ...details } = merged.dataApiDetails;
        Object.assign(merged, details);
      }
      Object.keys(merged).forEach(k => {
        this.$set(this.submitForm, k, merged[k]);
      });
    },
    validate(cb) {
      if (!this.$refs.formRef) return cb && cb(false);
      this.$refs.formRef.validate(cb);
    },
    handleCopy(text) {
      if (!text) {
        this.$message.warning("无可复制内容");
        return;
      }
      // 优先 Clipboard API
      if (navigator && navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard
          .writeText(text)
          .then(() => this.$message.success("复制成功"))
          .catch(() => this.fallbackCopy(text));
        return;
      }
      this.fallbackCopy(text);
    },
    fallbackCopy(text) {
      try {
        const input = document.createElement("textarea");
        input.value = text;
        input.style.position = "fixed";
        input.style.left = "-9999px";
        document.body.appendChild(input);
        input.select();
        document.execCommand("copy");
        document.body.removeChild(input);
        this.$message.success("复制成功");
      } catch (e) {
        this.$message.error("复制失败");
      }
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
