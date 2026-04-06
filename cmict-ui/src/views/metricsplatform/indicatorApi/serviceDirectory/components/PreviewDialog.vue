<!-- 预览弹窗（Vue2 版） -->
<template>
  <el-dialog
    title="预览"
    :visible.sync="dialogVisible"
    width="600px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
    @close="onClose"
  >
    <div class="preview-content">
      <div class="preview-item">
        <span class="label">服务名称：</span>
        <span class="value">{{ serviceData.apiName }}</span>
      </div>
      <div class="preview-item">
        <span class="label">服务编码：</span>
        <span class="value">{{ serviceData.apiCode }}</span>
      </div>
      <div class="preview-item">
        <span class="label">请求参数：</span>
        <div>
          <el-button
            v-if="serviceData.resultType === 'List<EXCEL>'"
            type="primary"
            size="small"
            @click="handleDownloadRequest"
          >下载EXCEL</el-button>
          <el-button v-else type="primary" size="small" @click="handleSendRequest">发送请求</el-button>
        </div>
      </div>
      <div class="params-table">
        <el-table :data="serviceData.params" border>
          <el-table-column prop="name" label="参数字段" />
          <el-table-column prop="value" label="参数值">
            <template slot-scope="scope">
              <el-input v-model="scope.row.value" placeholder="请输入参数值" />
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="preview-item"><span class="label">返回结果：</span></div>
      <div class="response-content">
        <pre>{{ formattedResponse }}</pre>
      </div>
    </div>
    <div slot="footer">
      <el-button @click="dialogVisible = false">关闭</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { previewServiceGetApi, previewServicePostApi } from "../api";

export default {
  name: "PreviewDialog",
  props: {
    visible: { type: Boolean, default: false },
    serviceData: {
      type: Object,
      default: () => ({
        id: "",
        apiName: "",
        apiCode: "",
        dpiURL: "",
        requestMethod: "",
        params: [],
        response: null,
        key: "",
        resultType: ""
      })
    }
  },
  data() {
    return {
      formattedResponse: ""
    };
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    }
  },
  methods: {
    onClose() {
      this.formattedResponse = "";
      (this.serviceData.params || []).forEach(p => { p.value = ""; });
    },
    async handleSendRequest() {
      try {
        if (!this.serviceData.dpiURL) {
          this.$message.warning("服务接口调用地址不存在");
          return;
        }
        const params = (this.serviceData.params || []).reduce((acc, curr) => {
          acc[curr.name] = curr.value;
          return acc;
        }, {});
        params.key = this.serviceData.key;
        const method = (this.serviceData.requestMethod || "POST").toUpperCase();
        let res;
        if (method === "GET") {
          res = await previewServiceGetApi(this.serviceData.dpiURL, params);
        } else {
          res = await previewServicePostApi(this.serviceData.dpiURL, params);
        }
        this.formattedResponse = JSON.stringify(res, null, 2);
      } catch (e) {
        console.error("请求失败", e);
        this.$message.error("请求失败");
      }
    },
    handleDownloadRequest() {
      try {
        if (!this.serviceData.dpiURL) {
          this.$message.warning("服务接口调用地址不存在");
          return;
        }
        const params = (this.serviceData.params || []).reduce((acc, curr) => {
          acc[curr.name] = curr.value;
          return acc;
        }, {});
        params.key = this.serviceData.key;
        const suburl = this.serviceData.dpiURL;
        const metricPath = "/";
        const idx = suburl.indexOf(metricPath);
        const suffix = idx !== -1 ? suburl.substring(idx + metricPath.length) : suburl;
        const queryString = Object.entries(params)
          .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
          .join("&");
        const hrefBase = window.location.href.split("#")[0];
        const fullUrl = hrefBase + "cmict/dbapi/" + suffix + "?" + queryString;
        this.formattedResponse = "下载成功！";
        window.open(fullUrl, "_blank");
      } catch (e) {
        console.error("请求失败", e);
        this.$message.error("请求失败");
      }
    }
  }
};
</script>

<style scoped>
.preview-content { padding: 10px; }
.preview-item { margin-bottom: 15px; display: flex; align-items: center; justify-content: space-between; }
.label { width: 80px; color: #606266; font-weight: 500; }
.value { color: #333; word-break: break-all; }
.params-table { margin-bottom: 15px; }
.response-content {
  background-color: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 10px;
  margin-bottom: 15px;
  min-height: 100px;
}
.response-content pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: monospace;
  font-size: 12px;
  line-height: 1.5;
  color: #333;
}
</style>
