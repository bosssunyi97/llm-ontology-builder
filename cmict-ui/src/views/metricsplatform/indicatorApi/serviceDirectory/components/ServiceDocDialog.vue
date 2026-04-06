<!-- 调用文档弹窗（Vue2 版） -->
<template>
  <el-dialog
    title="服务调用文档"
    :visible.sync="dialogVisible"
    width="800px"
    :close-on-click-modal="false"
    append-to-body
    @open="onOpen"
    @close="onClose"
  >
    <div class="doc-container">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="服务接口调用地址">
          <el-input v-model="serviceDetail.dpiURL" readonly class="copyable-input">
            <el-button slot="append" icon="el-icon-document-copy" @click="copyText(serviceDetail.dpiURL)" />
          </el-input>
        </el-descriptions-item>
        <el-descriptions-item label="服务编码">{{ serviceDetail.apiCode || "-" }}</el-descriptions-item>
        <el-descriptions-item label="服务名称">{{ serviceDetail.apiName || "-" }}</el-descriptions-item>
        <el-descriptions-item label="请求方式">{{ serviceDetail.requestMethod || "-" }}</el-descriptions-item>
      </el-descriptions>

      <div class="section-title">输入参数说明</div>
      <template v-if="serviceDetail.params && serviceDetail.params.length">
        <div class="params-container">
          <div
            v-for="(param, index) in serviceDetail.params"
            :key="index"
            class="param-column"
          >
            <div class="param-header">
              <span class="param-title">参数名称：{{ param.paramName || "未命名参数" }}</span>
            </div>
            <el-descriptions :column="1" border>
              <el-descriptions-item label="参数编码">{{ param.paramField || "-" }}</el-descriptions-item>
              <el-descriptions-item label="参数表达式">
                {{ param.paramField ? "#{param." + param.paramField + "}" : "-" }}
              </el-descriptions-item>
              <el-descriptions-item label="数据类型">{{ getFieldTypeName(param.fieldType) || "-" }}</el-descriptions-item>
              <el-descriptions-item label="数据校验">{{ param.regularExpression || "-" }}</el-descriptions-item>
              <el-descriptions-item label="是否空白检查">{{ param.required === 1 ? "是" : "否" }}</el-descriptions-item>
              <el-descriptions-item label="说明">{{ param.remark || "-" }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>
      </template>
      <div v-else class="no-params">暂无输入参数</div>

      <div class="section-title">请求示例</div>
      <div class="request-example">
        <el-input v-model="requestExample" type="textarea" :rows="6" readonly />
      </div>
    </div>
    <div slot="footer">
      <el-button @click="dialogVisible = false">关闭</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { getServiceDetailApi, getParamFieldTypeListApi } from "../api";

export default {
  name: "ServiceDocDialog",
  props: {
    visible: { type: Boolean, default: false },
    serviceInfo: { type: Object, default: () => ({}) }
  },
  data() {
    return {
      serviceDetail: {},
      fieldTypeOptions: [],
      requestExample: "{}"
    };
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    }
  },
  created() {
    this.getFieldTypeList();
  },
  methods: {
    onOpen() {
      if (this.serviceInfo && this.serviceInfo.id) {
        this.fetchServiceDetail();
      }
    },
    onClose() {
      this.serviceDetail = {};
      this.requestExample = "{}";
    },
    async getFieldTypeList() {
      try {
        const res = await getParamFieldTypeListApi();
        if (res && res.code === 200) {
          this.fieldTypeOptions = res.data || [];
        }
      } catch (e) {
        console.error("获取字段类型列表失败", e);
      }
    },
    getFieldTypeName(key) {
      const option = this.fieldTypeOptions.find(item => item.key === key);
      return option ? option.value : key;
    },
    async fetchServiceDetail() {
      try {
        const res = await getServiceDetailApi({ id: this.serviceInfo.id });
        if (res && res.code === 200) {
          this.serviceDetail = res.data || {};
          // 生成请求示例
          const userParam = this.serviceDetail.userParam;
          if (userParam) {
            try {
              const str = userParam.replace(/^"|"$/g, "");
              this.requestExample = JSON.stringify(JSON.parse(str), null, 2);
            } catch (e) {
              this.requestExample = userParam;
            }
          } else {
            this.requestExample = "{}";
          }
        }
      } catch (e) {
        console.error("获取服务详情失败", e);
        this.$message.error("获取服务详情失败");
      }
    },
    copyText(text) {
      if (!text) return;
      this.$copyText ? this.$copyText(text).then(() => {
        this.$message.success("复制成功");
      }).catch(() => {
        this.$message.error("复制失败");
      }) : navigator.clipboard.writeText(text).then(() => {
        this.$message.success("复制成功");
      }).catch(() => {
        this.$message.error("复制失败");
      });
    }
  }
};
</script>

<style scoped>
.doc-container { padding: 20px; }
.section-title {
  font-size: 16px;
  font-weight: bold;
  margin: 20px 0 10px;
  color: #409eff;
}
.params-container { display: flex; flex-wrap: wrap; gap: 20px; margin-bottom: 20px; }
.param-column {
  flex: 1;
  min-width: 300px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 15px;
}
.param-header { margin-bottom: 15px; padding-bottom: 10px; border-bottom: 1px dashed #ebeef5; }
.param-title { font-weight: bold; color: #409eff; }
.no-params { color: #909399; text-align: center; padding: 20px; }
.request-example { background-color: #f5f7fa; padding: 15px; border-radius: 4px; }
.copyable-input { width: 100%; }
</style>
